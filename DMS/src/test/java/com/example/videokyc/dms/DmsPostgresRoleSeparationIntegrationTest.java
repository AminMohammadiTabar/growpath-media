package com.example.videokyc.dms;

import com.example.videokyc.dms.observability.audit.AuditEventCommand;
import com.example.videokyc.dms.observability.audit.AuditEventRecorder;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Verifies PostgreSQL production role separation between {@code dms_migrator} (DDL/Flyway owner)
 * and {@code dms_runtime} (least-privilege application runtime user) against a real PostgreSQL 17
 * container:
 * <ul>
 *   <li>Flyway migrations run strictly as {@code dms_migrator}; DMS boots as {@code dms_runtime}
 *       with {@code spring.flyway.enabled=false} and {@code ddl-auto=validate}.</li>
 *   <li>End-to-end DMS file lifecycle (upload, download, metadata, logical delete, purge) and
 *       {@code AUTH_SERVICE} scope denial work under {@code dms_runtime}.</li>
 *   <li>{@code REQUIRED} audit rows roll back with business failure while {@code REQUIRES_NEW}
 *       audit rows survive outer rollback on real PostgreSQL.</li>
 *   <li>Database permissions reject {@code UPDATE}, {@code DELETE}, and {@code TRUNCATE} on
 *       {@code dms.audit_events}, {@code DELETE} on {@code dms.files}, and DDL in {@code dms}/{@code public}.</li>
 * </ul>
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {
        "dms.security.password=pg-runtime-admin-secret",
        "dms.security.auth-service.username=auth-service",
        "dms.security.auth-service.password=pg-runtime-service-secret"
})
@AutoConfigureMockMvc
class DmsPostgresRoleSeparationIntegrationTest {
    private static final String MIGRATOR_USER = "dms_migrator";
    private static final String MIGRATOR_PASS = "migrator-secret-only";
    private static final String RUNTIME_USER = "dms_runtime";
    private static final String RUNTIME_PASS = "runtime-secret-only";
    private static final Pattern ID = Pattern.compile("\"id\":\"([^\"]+)\"");
    private static final AtomicBoolean PROVISIONED = new AtomicBoolean(false);

    @TempDir static Path temporary;

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("video_identity_db")
            .withUsername("postgres_superuser")
            .withPassword("superuser-secret-only");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired AuditEventRecorder auditRecorder;
    @Autowired TransactionTemplate transactions;

    @DynamicPropertySource
    static void configureRuntimeRole(DynamicPropertyRegistry registry) throws Exception {
        provisionRolesAndMigrateOnce();
        // Boot the Spring Boot DMS runtime strictly as the least-privilege dms_runtime role.
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", () -> RUNTIME_USER);
        registry.add("spring.datasource.password", () -> RUNTIME_PASS);
        registry.add("spring.flyway.enabled", () -> "false");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("dms.storage.root", () -> temporary.resolve("pg-storage").toString());
    }

    private static void provisionRolesAndMigrateOnce() throws Exception {
        if (!PROVISIONED.compareAndSet(false, true)) {
            return;
        }
        String jdbcUrl = postgres.getJdbcUrl();

        // Step 1: Create separated roles and schema ownership as DBA/superuser.
        try (Connection conn = DriverManager.getConnection(jdbcUrl, postgres.getUsername(), postgres.getPassword());
             Statement st = conn.createStatement()) {
            st.execute("CREATE ROLE " + MIGRATOR_USER + " WITH LOGIN PASSWORD '" + MIGRATOR_PASS + "'");
            st.execute("CREATE ROLE " + RUNTIME_USER + " WITH LOGIN PASSWORD '" + RUNTIME_PASS + "'");
            st.execute("CREATE SCHEMA dms AUTHORIZATION " + MIGRATOR_USER);
            st.execute("REVOKE ALL ON SCHEMA dms FROM PUBLIC");
            st.execute("REVOKE CREATE ON SCHEMA public FROM PUBLIC");
            st.execute("GRANT USAGE ON SCHEMA dms TO " + RUNTIME_USER);
            st.execute("ALTER ROLE " + RUNTIME_USER + " SET search_path = dms");
        }

        // Step 2: Execute Flyway migrations strictly using the Migration Owner role (dms_migrator).
        Flyway flyway = Flyway.configure()
                .dataSource(jdbcUrl, MIGRATOR_USER, MIGRATOR_PASS)
                .schemas("dms")
                .defaultSchema("dms")
                .createSchemas(false)
                .locations("classpath:db/migration")
                .load();
        flyway.migrate();

        // Step 3: Apply least-privilege runtime grants as dms_migrator (no UPDATE/DELETE on audit_events).
        try (Connection conn = DriverManager.getConnection(jdbcUrl, MIGRATOR_USER, MIGRATOR_PASS);
             Statement st = conn.createStatement()) {
            st.execute("REVOKE ALL ON ALL TABLES IN SCHEMA dms FROM PUBLIC, " + RUNTIME_USER);
            st.execute("GRANT SELECT, INSERT, UPDATE ON TABLE dms.files TO " + RUNTIME_USER);
            st.execute("GRANT SELECT, INSERT ON TABLE dms.audit_events TO " + RUNTIME_USER);
            st.execute("GRANT SELECT ON TABLE dms.flyway_schema_history TO " + RUNTIME_USER);
            st.execute("ALTER DEFAULT PRIVILEGES FOR ROLE " + MIGRATOR_USER +
                    " IN SCHEMA dms REVOKE ALL ON TABLES FROM " + RUNTIME_USER);
        }
    }

    @Test
    @DisplayName("Runtime role: Full DMS file lifecycle and audit persistence succeed on PostgreSQL")
    void runtimeRoleExecutesFullLifecycleAndAudit() throws Exception {
        String currentUser = jdbc.queryForObject("SELECT current_user", String.class);
        assertThat(currentUser).isEqualTo(RUNTIME_USER);

        byte[] pdfBytes = "%PDF-1.7\npostgres-runtime-role\n%%EOF\n".getBytes(StandardCharsets.UTF_8);
        var upload = mvc.perform(multipart("/api/v1/dms/files")
                        .file(new MockMultipartFile("file", "pg-test.pdf", "application/pdf", pdfBytes))
                        .param("subsystem", "AUTH")
                        .param("ownerType", "SYSTEM")
                        .param("ownerReference", "SYSTEM-AUTH-REGISTER")
                        .with(httpBasic("dms-admin", "pg-runtime-admin-secret")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();

        var matcher = ID.matcher(upload.getResponse().getContentAsString());
        assertThat(matcher.find()).isTrue();
        String fileId = matcher.group(1);

        mvc.perform(get("/api/v1/dms/files/" + fileId + "/content")
                        .with(httpBasic("dms-admin", "pg-runtime-admin-secret")))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pdfBytes));

        // Scoped AUTH_SERVICE cannot touch SYSTEM-owned files; must deny and audit via REQUIRES_NEW.
        mvc.perform(get("/api/v1/dms/files/" + fileId + "/content")
                        .with(httpBasic("auth-service", "pg-runtime-service-secret")))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/v1/dms/files/" + fileId)
                        .with(httpBasic("dms-admin", "pg-runtime-admin-secret")))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/v1/dms/files/" + fileId + "/purge")
                        .with(httpBasic("dms-admin", "pg-runtime-admin-secret")))
                .andExpect(status().isNoContent());

        Integer purgedCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM dms.files WHERE id = ? AND status = 'PURGED'",
                Integer.class, UUID.fromString(fileId));
        assertThat(purgedCount).isEqualTo(1);

        Integer auditDeniedCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM dms.audit_events WHERE event_type = 'dms.file.access.denied' AND target_id = ?",
                Integer.class, fileId);
        assertThat(auditDeniedCount).isEqualTo(1);
    }

    @Test
    @DisplayName("Runtime role: REQUIRED audit rolls back while REQUIRES_NEW survives outer rollback on PostgreSQL")
    void auditTransactionPropagationWorksOnPostgres() {
        String requiredEvent = "dms.pg.test.required." + UUID.randomUUID();
        String independentEvent = "dms.pg.test.independent." + UUID.randomUUID();

        transactions.executeWithoutResult(status -> {
            auditRecorder.record(AuditEventCommand.of(
                    requiredEvent, "SYSTEM", null, null, null, "DMS_FILE", null, "SUCCESS", null, null, null));
            auditRecorder.recordIndependent(AuditEventCommand.of(
                    independentEvent, "SYSTEM", null, null, null, "DMS_FILE", null, "FAILURE", "SIMULATED_ROLLBACK", null, null));
            status.setRollbackOnly();
        });

        Integer requiredCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM dms.audit_events WHERE event_type = ?", Integer.class, requiredEvent);
        Integer independentCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM dms.audit_events WHERE event_type = ?", Integer.class, independentEvent);

        assertThat(requiredCount).isZero();
        assertThat(independentCount).isEqualTo(1);
    }

    @Test
    @DisplayName("Runtime role: PostgreSQL rejects UPDATE/DELETE/TRUNCATE on audit_events, DELETE on files, and DDL")
    void runtimeRoleIsBlockedFromMutatingAuditOrSchema() {
        // Ensure at least one audit row exists before testing mutation denials.
        auditRecorder.recordIndependent(AuditEventCommand.of(
                "dms.pg.role.probe", "SYSTEM", null, null, null, "DMS_API", null, "SUCCESS", null, null, null));

        // 1. Audit table must be strictly append-only at the database permission boundary.
        assertThatThrownBy(() -> jdbc.update("UPDATE dms.audit_events SET outcome = 'DENIED'"))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.update("DELETE FROM dms.audit_events"))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.execute("TRUNCATE TABLE dms.audit_events"))
                .isInstanceOf(DataAccessException.class);

        // 2. Runtime cannot physically delete metadata rows from dms.files.
        assertThatThrownBy(() -> jdbc.update("DELETE FROM dms.files"))
                .isInstanceOf(DataAccessException.class);

        // 3. Runtime cannot execute DDL in dms or public schemas.
        assertThatThrownBy(() -> jdbc.execute("CREATE TABLE dms.unauthorized_table (id INT)"))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.execute("CREATE TABLE public.unauthorized_table (id INT)"))
                .isInstanceOf(DataAccessException.class);
    }
}
