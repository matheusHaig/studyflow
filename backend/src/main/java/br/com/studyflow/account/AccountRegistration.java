package br.com.studyflow.account;

import java.util.Locale;
import java.util.Set;

import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@Profile({"local", "prod"})
class AccountRegistration {

    private static final Set<String> COMMON_PASSWORDS = Set.of(
            "123456789012345", "1234567890123456", "12345678901234567890",
            "passwordpassword", "qwertyuiopasdfgh", "senha1234567890",
            "studyflow123456", "studyflow123456789", "studyflowstudyflow",
            "studyflow@123456", "studyflow2026!!");

    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final PwnedPasswords pwnedPasswords;

    AccountRegistration(AccountRepository accounts, PasswordEncoder encoder, PwnedPasswords pwnedPasswords) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.pwnedPasswords = pwnedPasswords;
    }

    long register(Credentials credentials) {
        String password = credentials.password();
        int length = password.codePointCount(0, password.length());
        if (length < 15 || length > 128) {
            throw new AccountError(BAD_REQUEST, "invalid_password_length");
        }
        if (COMMON_PASSWORDS.contains(password.toLowerCase(Locale.ROOT))
                || pwnedPasswords.contains(password)) {
            throw new AccountError(BAD_REQUEST, "choose_another_password");
        }
        return accounts.insert(credentials.email(), encoder.encode(password))
                .orElseThrow(() -> new AccountError(BAD_REQUEST, "registration_failed"));
    }
}
