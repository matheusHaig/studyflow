package br.com.studyflow.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "catalog_topic")
class Topic extends CatalogItem {
    @Column(name = "subject_id", nullable = false, updatable = false)
    private long subjectId;

    protected Topic() {}

    Topic(long subjectId, long ownerId, CatalogName name) {
        super(ownerId, name);
        this.subjectId = subjectId;
    }
}
