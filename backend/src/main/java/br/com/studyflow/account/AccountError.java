package br.com.studyflow.account;

import org.springframework.http.HttpStatus;

class AccountError extends RuntimeException {
    private final HttpStatus status;

    AccountError(HttpStatus status, String code) {
        super(code);
        this.status = status;
    }

    HttpStatus status() {
        return status;
    }
}
