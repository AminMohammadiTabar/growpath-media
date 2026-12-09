package com.example.videokyc.dms;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Authoritative integration test verifying DMS PostgreSQL Flyway migrations ({@code db/migration/} V1 and V2),
 * upgrade path, Hibernate {@code validate}, and PostgreSQL-specific check/unique constraints
 * against a real PostgreSQL 17 container.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "dms.security.password=test-only-pg-migration-passphrase")
class DmsPostgresMigrationIntegrationTest {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("video_identity_db")
            .withUsername("vik_local")
            .withPassword("change-me-local-only");

    @DynamicPropertySource
    static void configurePostgres(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.flyway.locations", () -> "classpath:db/migration");
        registry.add("spring.flyway.schemas", () -> "dms");
        registry.add("spring.flyway.default-schema", () -> "dms");
        registry.add("spring.flyway.create-schemas", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("PostgreSQL: Should verify V1-V2 tables exist in schema dms")
    void shouldVerifyAllTablesExistInPostgres() {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'dms'",
                Integer.class
        );
        // Expecting files, audit_events, and flyway_schema_history.
        assertThat(count).isGreaterThanOrEqualTo(3);
    }

    @Test
    @DisplayName("PostgreSQL: Should verify clean upgrade path from V1 to V2 on real PostgreSQL")
    void shouldVerifyPostgresUpgradePathFromV1ToV2() {
        String user = postgres.getUsername();
        String pass = postgres.getPassword();

        // Use a dedicated database inside the container so schema `dms` does not collide.
        jdbc.execute("CREATE DATABASE dms_upgrade_db");
        String upgradeDbUrl = postgres.getJdbcUrl().replace("/video_identity_db", "/dms_upgrade_db");

        // Step 1: Migrate only V1 in the fresh database.
        Flyway flywayV1 = Flyway.configure()
                .dataSource(upgradeDbUrl, user, pass)
                .schemas("dms")
                .defaultSchema("dms")
                .createSchemas(true)
                .locations("classpath:db/migration")
                .target("1")
                .load();
        flywayV1.migrate();
        assertThat(flywayV1.info().current().getVersion().getVersion()).isEqualTo("1");

        // Step 2: Upgrade existing V1 database to V2.
        Flyway flywayLatest = Flyway.configure()
                .dataSource(upgradeDbUrl, user, pass)
                .schemas("dms")
                .defaultSchema("dms")
                .locations("classpath:db/migration")
                .load();
        flywayLatest.migrate();
        assertThat(flywayLatest.info().current().getVersion().getVersion()).isEqualTo("2");
    }

    @Test
    @DisplayName("PostgreSQL: Should enforce UNIQUE relative_path and check constraints on dms.files")
    void shouldEnforceDmsFilesConstraints() {
        UUID firstId = UUID.randomUUID();
        String path = "AUTH/2026/12/01/SYSTEM-AUTH-REGISTER/" + firstId + ".pdf";
        jdbc.update(
                "INSERT INTO dms.files (id, subsystem_key, owner_type, owner_reference, original_filename, " +
                        "stored_filename, relative_path, content_type, size_bytes, status) " +
                        "VALUES (?, 'AUTH', 'SYSTEM', 'SYSTEM-AUTH-REGISTER', 'doc.pdf', ?, ?, 'application/pdf', 128, 'ACTIVE')",
                firstId, firstId + ".pdf", path
        );

        // Duplicate relative_path must fail unique constraint.
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO dms.files (id, subsystem_key, owner_type, owner_reference, original_filename, " +
                        "stored_filename, relative_path, content_type, size_bytes, status) " +
                        "VALUES (?, 'AUTH', 'SYSTEM', 'SYSTEM-AUTH-REGISTER', 'doc2.pdf', 'other.pdf', ?, 'application/pdf', 128, 'ACTIVE')",
                UUID.randomUUID(), path
        )).isInstanceOf(DataIntegrityViolationException.class);

        // Negative file size must fail ck_dms_files_size.
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO dms.files (id, subsystem_key, owner_type, owner_reference, original_filename, " +
                        "stored_filename, relative_path, content_type, size_bytes, status) " +
                        "VALUES (?, 'AUTH', 'SYSTEM', 'SYSTEM-AUTH-REGISTER', 'bad.pdf', 'bad.pdf', ?, 'application/pdf', -1, 'ACTIVE')",
                UUID.randomUUID(), "AUTH/2026/12/01/SYSTEM-AUTH-REGISTER/" + UUID.randomUUID() + ".pdf"
        )).isInstanceOf(DataIntegrityViolationException.class);

        // Invalid status must fail ck_dms_files_status.
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO dms.files (id, subsystem_key, owner_type, owner_reference, original_filename, " +
                        "stored_filename, relative_path, content_type, size_bytes, status) " +
                        "VALUES (?, 'AUTH', 'SYSTEM', 'SYSTEM-AUTH-REGISTER', 'bad2.pdf', 'bad2.pdf', ?, 'application/pdf', 10, 'UNKNOWN_STATUS')",
                UUID.randomUUID(), "AUTH/2026/12/01/SYSTEM-AUTH-REGISTER/" + UUID.randomUUID() + ".pdf"
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("PostgreSQL: Should enforce check constraints on dms.audit_events")
    void shouldEnforceAuditEventsConstraints() {
        // Invalid actor_type must fail ck_dms_audit_actor_type.
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO dms.audit_events (id, service_name, event_type, event_version, occurred_at, actor_type, outcome) " +
                        "VALUES (?, 'dms', 'dms.test', 1, ?, 'INVALID_ACTOR', 'SUCCESS')",
                UUID.randomUUID(), java.sql.Timestamp.from(Instant.now())
        )).isInstanceOf(DataIntegrityViolationException.class);

        // Invalid outcome must fail ck_dms_audit_outcome.
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO dms.audit_events (id, service_name, event_type, event_version, occurred_at, actor_type, outcome) " +
                        "VALUES (?, 'dms', 'dms.test', 1, ?, 'ADMIN', 'MAYBE')",
                UUID.randomUUID(), java.sql.Timestamp.from(Instant.now())
        )).isInstanceOf(DataIntegrityViolationException.class);
    }
}
