package br.com.studyflow.account;

import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record Credentials(
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password) {

    Credentials {
        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT);
        }
    }

    @Override
    public String toString() {
        return "Credentials[redacted]";
    }
}
