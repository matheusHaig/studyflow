package br.com.studyflow.catalog;

import org.springframework.http.HttpStatus;

class CatalogError extends RuntimeException {
    final HttpStatus status;

    CatalogError(HttpStatus status, String code) {
        super(code);
        this.status = status;
    }

    static CatalogError unavailable() {
        return new CatalogError(HttpStatus.NOT_FOUND, "item_unavailable");
    }

    static CatalogError duplicate() {
        return new CatalogError(HttpStatus.CONFLICT, "name_in_use");
    }
}
