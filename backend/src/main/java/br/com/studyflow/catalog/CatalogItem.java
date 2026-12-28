package br.com.studyflow.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

@MappedSuperclass
abstract class CatalogItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_id", updatable = false)
    private Long ownerId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "name_key", nullable = false)
    private String nameKey;

    protected CatalogItem() {}

    CatalogItem(long ownerId, CatalogName name) {
        this.ownerId = ownerId;
        rename(name);
    }

    void rename(CatalogName value) {
        name = value.display();
        nameKey = value.key();
    }

    ItemView view() {
        return new ItemView(id, name, ownerId == null);
    }

    record ItemView(long id, String name, boolean global) {}
}
