package br.com.studyflow.account;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordPolicyTest {

    @Test
    void ignoresPaddingAndRejectsInvalidRangeResponses() {
        String suffix = "A".repeat(35);
        assertThat(PwnedPasswords.hasMatch(suffix + ":0", suffix)).isFalse();
        assertThat(PwnedPasswords.hasMatch("B".repeat(35) + ":0\r\n" + suffix + ":15", suffix)).isTrue();
        assertThatThrownBy(() -> PwnedPasswords.hasMatch("invalid", suffix))
                .isInstanceOf(AccountError.class).hasMessage("registration_unavailable");
    }

    @Test
    void keepsSpacesAndFinalUnicodeCharacterOfLongPasswords() {
        var encoder = new PasswordConfiguration().passwordEncoder();
        String prefix = " " + "🌟".repeat(126);
        String hash = encoder.encode(prefix + " ");
        assertThat(hash).startsWith("$argon2id$").contains("m=19456,t=2,p=1");
        assertThat(encoder.matches(prefix + " ", hash)).isTrue();
        assertThat(encoder.matches(prefix + "x", hash)).isFalse();
        assertThat(encoder.matches(prefix, hash)).isFalse();
    }
}
