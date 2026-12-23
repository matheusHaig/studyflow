package br.com.studyflow.account;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class AccountAccessIT extends AccountHttpTestSupport {
    @Autowired
    JdbcTemplate database;
    @Autowired
    AttemptLimiter limiter;

    private String email;
    private final String password = " " + UUID.randomUUID() + " ";

    @BeforeEach
    void chooseAddress() {
        email = address();
    }

    @Test
    void registersNormalizesAndKeepsEachAccountInItsOwnSession(CapturedOutput output) throws Exception {
        var first = new Client();
        var second = new Client();
        String otherEmail = UUID.randomUUID() + "@example.net";
        var registration = first.credentials("register", " " + email.toUpperCase(Locale.ROOT) + " ", password);

        assertThat(registration.statusCode()).isEqualTo(201);
        assertThat(registration.body()).contains(email).doesNotContain(password);
        assertThat(registration.headers().firstValue("Cache-Control").orElseThrow()).contains("no-store");
        assertThat(first.get("session").body()).isEqualTo(registration.body());
        assertThat(second.get("session").statusCode()).isEqualTo(401);
        var other = second.credentials("register", otherEmail, password);
        assertThat(other.statusCode()).isEqualTo(201);
        assertThat(second.get("session").body()).contains(otherEmail).doesNotContain(email);
        assertThat(first.get("session").body()).contains(email).doesNotContain(otherEmail);

        String hash = database.queryForObject("select password_hash from app_user where email = ?", String.class, email);
        assertThat(hash).startsWith("$argon2id$").isNotEqualTo(password);
        assertThat(registration.body()).doesNotContain(hash);
        assertThat(output).doesNotContain(password, hash);
    }

    @Test
    void validatesPayloadAndPasswordBoundaries() throws Exception {
        var client = new Client();
        expectCode(client.post("register", Map.of("password", password)), 400, "invalid_input");
        expectCode(client.post("register", Map.of("email", email)), 400, "invalid_input");
        expectCode(client.credentials("register", "invalid", password), 400, "invalid_input");
        String domain = "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(57) + ".org";
        String localPart = UUID.randomUUID() + "a".repeat(28);
        expectCode(client.credentials("register", localPart + "b@" + domain, password), 400, "invalid_input");
        var boundary = client.credentials("register", localPart + "@" + domain, "🌟" + "x".repeat(13) + " ");
        assertThat(boundary.statusCode()).isEqualTo(201);

        var rejected = new Client();
        expectCode(rejected.credentials("register", email, "x".repeat(14)), 400, "invalid_password_length");
        expectCode(rejected.credentials("register", email, "x".repeat(129)), 400, "invalid_password_length");
        assertThat(rejected.get("session").statusCode()).isEqualTo(401);
        String unicode = " " + "🌟".repeat(126) + " ";
        assertThat(rejected.credentials("register", email, unicode).statusCode()).isEqualTo(201);
        expectCode(new Client().credentials("login", email, unicode.strip()), 401, "invalid_credentials");
        assertThat(new Client().credentials("login", email, unicode).statusCode()).isEqualTo(200);
    }

    @Test
    void blocksCommonAndCompromisedPasswordsAndFailsClosedOnProviderOutage() throws Exception {
        var client = new Client();
        expectCode(client.credentials("register", email, "studyflowstudyflow"), 400, "choose_another_password");
        when(passwordCheck.contains(password)).thenReturn(true).thenThrow(
                new AccountError(HttpStatus.SERVICE_UNAVAILABLE, "registration_unavailable"));
        expectCode(client.credentials("register", email, password), 400, "choose_another_password");
        expectCode(client.credentials("register", email, password), 503, "registration_unavailable");
        assertThat(client.get("session").statusCode()).isEqualTo(401);
        assertThat(accountCount()).isZero();
    }

    @Test
    void enforcesUniqueRegistrationAcrossConcurrentAndSequentialRequests() throws Exception {
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = workers.submit(() -> new Client().credentials("register", email, password));
            var second = workers.submit(() -> new Client().credentials("register", email, password));
            assertThat(List.of(first.get().statusCode(), second.get().statusCode()))
                    .containsExactlyInAnyOrder(201, 400);
        }
        var duplicate = new Client();
        expectCode(duplicate.credentials("register", email, password), 400, "registration_failed");
        assertThat(duplicate.get("session").statusCode()).isEqualTo(401);
        assertThat(accountCount()).isEqualTo(1);
    }

    @Test
    void doesNotOpenASessionWhenPostgresRejectsTheWrite(CapturedOutput output) throws Exception {
        // The constraint affects only this test's generated address.
        String constraint = "reject_" + UUID.randomUUID().toString().replace("-", "");
        database.execute("alter table app_user add constraint " + constraint
                + " check (email <> '" + email + "')");
        try {
            var client = new Client();
            expectCode(client.credentials("register", email, password), 503, "temporarily_unavailable");
            assertThat(client.get("session").statusCode()).isEqualTo(401);
            assertThat(accountCount()).isZero();
            assertThat(output).doesNotContain(email, password, "$argon2id$");
        } finally {
            database.execute("alter table app_user drop constraint " + constraint);
        }
    }

    @Test
    void usesTheSamePublicLoginErrorAndInvalidatesTheSessionOnLogout() throws Exception {
        var client = new Client();
        assertThat(client.send(client.request("register")
                .POST(HttpRequest.BodyPublishers.noBody())).statusCode()).isEqualTo(403);
        var registration = client.credentials("register", email, password);
        assertThat(registration.statusCode()).isEqualTo(201);
        assertThat(registration.headers().allValues("Set-Cookie"))
                .anyMatch(cookie -> cookie.startsWith("JSESSIONID=") && cookie.contains("Max-Age=86400"));
        var previous = client.cookie("JSESSIONID");
        assertThat(previous.isHttpOnly()).isTrue();
        assertThat(client.post("logout", Map.of()).statusCode()).isEqualTo(204);
        assertThat(client.get("session").statusCode()).isEqualTo(401);
        var independent = new Client();
        assertThat(independent.send(independent.request("session")
                .header("Cookie", "JSESSIONID=" + previous.getValue())).statusCode()).isEqualTo(401);

        var wrong = client.credentials("login", email, password.strip());
        var unknown = client.credentials("login", address(), password);
        expectCode(wrong, 401, "invalid_credentials");
        assertThat(unknown.statusCode()).isEqualTo(wrong.statusCode());
        assertThat(unknown.body()).isEqualTo(wrong.body());
        assertThat(unknown.headers().firstValue("Content-Type")).isEqualTo(wrong.headers().firstValue("Content-Type"));
        assertThat(client.credentials("login", " " + email.toUpperCase(Locale.ROOT) + " ", password)
                .statusCode()).isEqualTo(200);
        assertThat(client.cookie("JSESSIONID").getValue()).isNotEqualTo(previous.getValue());
        assertThat(client.post("logout", Map.of()).statusCode()).isEqualTo(204);
    }

    @Test
    void enforcesIdleAndAbsoluteExpirationOverHttp() throws Exception {
        var client = new Client();
        assertThat(client.credentials("register", email, password).statusCode()).isEqualTo(201);
        advance(Duration.ofMinutes(59));
        assertThat(client.get("session").statusCode()).isEqualTo(200);
        assertThat(client.get("csrf").statusCode()).isEqualTo(204);
        advance(Duration.ofMinutes(1));
        assertThat(client.get("session").statusCode()).isEqualTo(401);

        assertThat(client.credentials("login", email, password).statusCode()).isEqualTo(200);
        for (int i = 0; i < 47; i++) {
            advance(Duration.ofMinutes(30));
            assertThat(client.activity().statusCode()).isEqualTo(200);
        }
        advance(Duration.ofMinutes(29));
        assertThat(client.activity().statusCode()).isEqualTo(200);
        advance(Duration.ofMinutes(1));
        assertThat(client.get("session").statusCode()).isEqualTo(401);
    }

    @Test
    void enforcesLoginAndRegistrationLimitsAndOpensANewWindow() throws Exception {
        var client = new Client();
        for (int i = 0; i < 5; i++) {
            expectCode(client.credentials("login", email, password), 401, "invalid_credentials");
        }
        var denied = client.credentials("login", email, password);
        expectCode(denied, 429, "try_again_later");
        assertThat(denied.headers().firstValue("Retry-After")).contains("900");

        for (int i = 0; i < 3; i++) {
            expectCode(client.credentials("register", email, "short"), 400, "invalid_password_length");
        }
        expectCode(client.credentials("register", email, password), 429, "try_again_later");
        assertThat(client.get("session").statusCode()).isEqualTo(401);
        assertThat(accountCount()).isZero();
        advance(Duration.ofMinutes(15));
        assertThat(client.credentials("register", email, password).statusCode()).isEqualTo(201);
        assertThat(new Client().credentials("login", email, password).statusCode()).isEqualTo(200);
    }

    @Test
    void admitsOnlyTheConfiguredConcurrentQuotaAndKeepsOriginQuotasIndependent() throws Exception {
        String origin = UUID.randomUUID().toString();
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            Callable<Boolean> attempt = () -> {
                try {
                    limiter.checkLogin(origin, email);
                    return true;
                } catch (AttemptLimiter.LimitReached denied) {
                    return false;
                }
            };
            var admitted = workers.invokeAll(Collections.nCopies(15, attempt));
            int total = 0;
            for (var result : admitted) {
                if (result.get()) {
                    total++;
                }
            }
            assertThat(total).isEqualTo(5);
        }
        for (int i = 0; i < 25; i++) {
            limiter.checkLogin(origin, address());
        }
        assertThrows(AttemptLimiter.LimitReached.class, () -> limiter.checkLogin(origin, address()));
        for (int i = 0; i < 15; i++) {
            limiter.checkRegistration(origin, address());
        }
        assertThrows(AttemptLimiter.LimitReached.class, () -> limiter.checkRegistration(origin, address()));
    }

    private int accountCount() {
        return database.queryForObject("select count(*) from app_user where email = ?", Integer.class, email);
    }

    private static String address() {
        return UUID.randomUUID() + "@example.org";
    }

    private static void expectCode(HttpResponse<String> response, int expectedStatus, String code) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(expectedStatus);
        assertThat(response.body()).isEqualTo("{\"code\":\"" + code + "\"}");
    }
}
