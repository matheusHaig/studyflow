package br.com.studyflow.catalog;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "catalog_subject")
class Subject extends CatalogItem {
    protected Subject() {}

    Subject(long ownerId, CatalogName name) {
        super(ownerId, name);
    }
}
