package br.com.studyflow;

import java.util.List;
import java.util.Map;
import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.assertj.core.api.Assertions.assertThat;

class LocalPersistenceIT {
    @Test
    void appliesAndValidatesMigrationAcrossLocalApplicationStarts() {
        var database = new DriverManagerDataSource(
                requiredEnvironmentVariable("SPRING_DATASOURCE_URL"),
                requiredEnvironmentVariable("SPRING_DATASOURCE_USERNAME"),
                requiredEnvironmentVariable("SPRING_DATASOURCE_PASSWORD"));
        assertThat(new JdbcTemplate(database).queryForObject(
                "SELECT to_regclass('flyway_schema_history') IS NULL", Boolean.class))
                .as("integration database starts without a Flyway history")
                .isTrue();

        List<Map<String, Object>> initialHistory;
        try (var context = startLocalApplication()) {
            var jdbc = new JdbcTemplate(context.getBean(DataSource.class));
            assertThat(jdbc.queryForObject("SELECT 1", Integer.class)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM sf003_migration_probe", Long.class))
                    .isZero();
            initialHistory = versionedHistory(jdbc);
            assertThat(initialHistory).singleElement().satisfies(entry -> assertThat(entry)
                    .containsEntry("version", "1")
                    .containsEntry("script", "V1__create_migration_probe.sql")
                    .containsEntry("success", true));
        }

        try (var context = startLocalApplication()) {
            var jdbc = new JdbcTemplate(context.getBean(DataSource.class));
            assertThat(context.getEnvironment().getProperty("spring.flyway.validate-on-migrate", Boolean.class))
                    .isTrue();
            assertThat(versionedHistory(jdbc)).isEqualTo(initialHistory);
        }
    }

    private ConfigurableApplicationContext startLocalApplication() {
        return new SpringApplicationBuilder(StudyFlowApplication.class)
                .profiles("local")
                .web(WebApplicationType.NONE)
                .run("--spring.flyway.locations=classpath:db/test-migration",
                        "--spring.jpa.hibernate.ddl-auto=none");
    }

    private List<Map<String, Object>> versionedHistory(JdbcTemplate jdbc) {
        return jdbc.queryForList("""
                SELECT installed_rank, version, script, checksum, installed_on, success
                FROM flyway_schema_history
                WHERE version IS NOT NULL
                ORDER BY installed_rank
                """);
    }

    private String requiredEnvironmentVariable(String name) {
        String value = System.getenv(name);
        assertThat(value).as("environment variable %s", name).isNotBlank();
        return value;
    }
}
