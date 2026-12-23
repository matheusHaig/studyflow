package br.com.studyflow.account;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SessionLifetimeTest {
    private final Instant start = Instant.EPOCH;
    private final SessionLifetimeFilter.Lifetime lifetime = new SessionLifetimeFilter.Lifetime(start);

    @Test
    void backgroundChecksDoNotExtendIdleLimit() {
        assertThat(lifetime.accept(start.plusSeconds(3599), false)).isTrue();
        assertThat(lifetime.accept(start.plusSeconds(3600), true)).isFalse();
    }

    @Test
    void regularActivityCannotExtendAbsoluteLimit() {
        for (int minutes = 30; minutes < 1440; minutes += 30) {
            assertThat(lifetime.accept(start.plusSeconds(minutes * 60L), true)).isTrue();
        }
        assertThat(lifetime.accept(start.plusSeconds(86399), true)).isTrue();
        assertThat(lifetime.accept(start.plusSeconds(86400), true)).isFalse();
    }
}
