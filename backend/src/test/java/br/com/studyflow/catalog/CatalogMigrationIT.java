package br.com.studyflow.catalog;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogMigrationIT {
    @Test
    void upgradesExistingAccountAndPreservesGlobalIdsAcrossRestarts(@TempDir Path previous) throws IOException {
        for (String file : new String[]{"V1__create_app_user.sql", "V2__create_auth_attempt_window.sql"}) {
            try (var sql = getClass().getResourceAsStream("/db/migration/" + file)) {
                Files.copy(sql, previous.resolve(file));
            }
        }

        var source = new DriverManagerDataSource(System.getenv("SPRING_DATASOURCE_URL"),
                System.getenv("SPRING_DATASOURCE_USERNAME"), System.getenv("SPRING_DATASOURCE_PASSWORD"));
        String schema = "catalog_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        source.setSchema(schema);
        var sql = new JdbcTemplate(source);
        sql.execute("create schema " + schema);
        Flyway.configure().dataSource(source).defaultSchema(schema)
                .locations("filesystem:" + previous).load().migrate();
        sql.update("insert into app_user (email, password_hash) values (?, ?)",
                "existing@example.org", UUID.randomUUID().toString());
        var account = sql.queryForMap("select * from app_user");

        var flyway = Flyway.configure().dataSource(source).defaultSchema(schema).load();
        flyway.migrate();
        String catalog = """
                select s.id as subject_id, s.name as subject, s.name_key as subject_key,
                       t.id as topic_id, t.name as topic, t.name_key as topic_key
                from catalog_subject s join catalog_topic t on s.id = t.subject_id
                where s.owner_id is null and t.owner_id is null order by s.id, t.id
                """;
        var initial = sql.queryForList(catalog);
        assertThat(initial).hasSize(56);
        assertThat(initial.stream().map(row -> row.get("subject_id")).distinct().count()).isEqualTo(14);
        for (var row : initial) {
            assertThat(row.get("subject_key")).isEqualTo(CatalogName.from((String) row.get("subject")).key());
            assertThat(row.get("topic_key")).isEqualTo(CatalogName.from((String) row.get("topic")).key());
        }
        flyway.migrate();
        assertThat(sql.queryForMap("select * from app_user")).isEqualTo(account);
        assertThat(sql.queryForList(catalog)).isEqualTo(initial);
    }
}
