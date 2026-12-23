package br.com.studyflow.account;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile({"local", "prod"})
@ConditionalOnWebApplication
class AttemptLimiter {
    private static final String INCREMENT = """
            INSERT INTO auth_attempt_window AS current_window (scope_key, attempts, expires_at)
            VALUES (:key, 1, :end)
            ON CONFLICT (scope_key) DO UPDATE SET
                attempts = CASE WHEN current_window.expires_at <= :now
                    THEN 1 ELSE current_window.attempts + 1 END,
                expires_at = CASE WHEN current_window.expires_at <= :now
                    THEN EXCLUDED.expires_at ELSE current_window.expires_at END
            RETURNING attempts, expires_at
            """;

    private final JdbcClient database;
    private final Clock clock;
    private final SecretKeySpec key;
    private final Duration window;
    private final Quota login;
    private final Quota registration;

    private record Quota(String flow, int byOrigin, int byEmailAndOrigin) {
        Quota {
            if (byOrigin < 1 || byEmailAndOrigin < 1) {
                throw new IllegalArgumentException("Attempt limits must be positive");
            }
        }
    }

    AttemptLimiter(JdbcClient database, Clock clock,
                   @Value("${studyflow.limits.secret}") String secret,
                   @Value("${studyflow.limits.window:15m}") Duration window,
                   @Value("${studyflow.limits.login-origin:30}") int loginOrigin,
                   @Value("${studyflow.limits.login-pair:5}") int loginPair,
                   @Value("${studyflow.limits.register-origin:15}") int registerOrigin,
                   @Value("${studyflow.limits.register-pair:3}") int registerPair) {
        if (secret.isBlank() || secret.length() < 32 || !window.isPositive()) {
            throw new IllegalArgumentException("Check the attempt window and key (minimum 32 characters)");
        }
        this.database = database;
        this.clock = clock;
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.window = window;
        this.login = new Quota("login", loginOrigin, loginPair);
        this.registration = new Quota("register", registerOrigin, registerPair);
    }

    @Transactional
    public void checkLogin(String origin, String email) {
        admit(login, origin, email);
    }

    @Transactional
    public void checkRegistration(String origin, String email) {
        admit(registration, origin, email);
    }

    private void admit(Quota quota, String origin, String email) {
        // Keep the comparison and the stored deadline at PostgreSQL timestamp precision.
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        String scope = quota.flow() + "/" + origin;
        increment(scope, quota.byOrigin(), now);
        increment(scope + "/" + email, quota.byEmailAndOrigin(), now);
    }

    private void increment(String scope, int limit, Instant now) {
        database.sql(INCREMENT)
                .param("key", pseudonym(scope))
                .param("now", Timestamp.from(now))
                .param("end", Timestamp.from(now.plus(window)))
                .query((row, index) -> {
                    if (row.getInt("attempts") > limit) {
                        // Roll back both increments, including the origin count.
                        Instant expiry = row.getTimestamp("expires_at").toInstant();
                        throw new LimitReached(Duration.between(now, expiry));
                    }
                    return row.getInt("attempts");
                }).single();
    }

    private byte[] pseudonym(String scope) {
        try {
            var mac = Mac.getInstance(key.getAlgorithm());
            mac.init(key);
            return mac.doFinal(scope.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException(failure);
        }
    }

    @Scheduled(fixedDelayString = "PT15M")
    void removeExpired() {
        database.sql("DELETE FROM auth_attempt_window WHERE expires_at <= :now")
                .param("now", Timestamp.from(clock.instant())).update();
    }

    static final class LimitReached extends RuntimeException {
        final long retryAfterSeconds;

        LimitReached(Duration remaining) {
            retryAfterSeconds = Math.max(1, remaining.plusNanos(999_999_999).toSeconds());
        }
    }
}
