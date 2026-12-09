package com.example.videokyc.dms;

import com.example.videokyc.dms.service.DmsFileService;
import com.example.videokyc.dms.service.DmsRetentionPurgeScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests covering owner-scoped file listing ({@code GET /api/v1/dms/files})
 * and scheduled retention purge behavior ({@link DmsFileService#purgeExpiredDeletedFiles}).
 */
@SpringBootTest(properties = {
        "dms.security.password=admin-list-secret",
        "dms.security.auth-service.username=auth-service",
        "dms.security.auth-service.password=auth-list-secret",
        "dms.security.service-clients.billing.username=billing-service",
        "dms.security.service-clients.billing.password=billing-list-secret",
        "dms.security.service-clients.billing.allowed-subsystems=BILLING",
        "dms.security.service-clients.billing.allowed-owner-types=USER,SYSTEM",
        "dms.security.service-clients.billing.allow-metadata-read=true",
        "dms.security.service-clients.archive.username=archive-service",
        "dms.security.service-clients.archive.password=archive-list-secret",
        "dms.security.service-clients.archive.allowed-subsystems=ARCHIVE",
        "dms.security.service-clients.archive.allowed-owner-types=USER",
        "dms.security.service-clients.archive.allow-metadata-read=false"
})
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class DmsListingAndRetentionPurgeH2IntegrationTest {
    private static final Pattern ID = Pattern.compile("\"id\":\"([^\"]+)\"");

    @TempDir static Path temporary;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired DmsFileService fileService;
    @Autowired ApplicationContext context;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry props) {
        props.add("spring.datasource.url", () ->
                "jdbc:h2:mem:dms_listing_retention;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        props.add("dms.storage.root", () -> temporary.resolve("storage").toString());
    }

    @Test
    void listsOwnerFilesWithPaginationStatusFilterAndStrictScopeAuthorization() throws Exception {
        byte[] pdfBytes = "%PDF-1.7\nlisting-sample\n%%EOF\n".getBytes(StandardCharsets.UTF_8);
        String userId = UUID.randomUUID().toString();

        // Upload two BILLING files for the same user, then soft-delete the first one.
        String firstId = uploadAndExtractId("BILLING", "USER", userId, "first.pdf", pdfBytes);
        String secondId = uploadAndExtractId("BILLING", "USER", userId, "second.pdf", pdfBytes);
        mvc.perform(delete("/api/v1/dms/files/" + firstId)
                        .with(httpBasic("dms-admin", "admin-list-secret")))
                .andExpect(status().isNoContent());

        // Configured service client with allow-metadata-read=true can list its own subsystem & filter by status.
        mvc.perform(get("/api/v1/dms/files")
                        .param("subsystem", "billing")
                        .param("ownerType", "USER")
                        .param("ownerReference", userId)
                        .param("status", "ACTIVE")
                        .param("page", "0")
                        .param("size", "10")
                        .with(httpBasic("billing-service", "billing-list-secret")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(secondId))
                .andExpect(jsonPath("$.items[0].relativePath").doesNotExist());

        // Admin can list across all statuses (ACTIVE + DELETED) for the owner.
        mvc.perform(get("/api/v1/dms/files")
                        .param("subsystem", "BILLING")
                        .param("ownerType", "USER")
                        .param("ownerReference", userId)
                        .with(httpBasic("dms-admin", "admin-list-secret")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        // Cross-subsystem and disallowed service-client listings must be denied with 403.
        mvc.perform(get("/api/v1/dms/files")
                        .param("subsystem", "AUTH")
                        .param("ownerType", "USER")
                        .param("ownerReference", userId)
                        .with(httpBasic("billing-service", "billing-list-secret")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/dms/files")
                        .param("subsystem", "ARCHIVE")
                        .param("ownerType", "USER")
                        .param("ownerReference", userId)
                        .with(httpBasic("archive-service", "archive-list-secret")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/dms/files")
                        .param("subsystem", "AUTH")
                        .param("ownerType", "USER")
                        .param("ownerReference", userId)
                        .with(httpBasic("auth-service", "auth-list-secret")))
                .andExpect(status().isForbidden());
    }

    @Test
    void retentionPurgeOnlyRemovesExpiredDeletedFilesAndAuditsAsSystem() throws Exception {
        // Scheduler bean must stay disabled by default when dms.retention.auto-purge.enabled is false.
        assertTrue(context.getBeansOfType(DmsRetentionPurgeScheduler.class).isEmpty());

        byte[] pdfBytes = "%PDF-1.7\nretention-sample\n%%EOF\n".getBytes(StandardCharsets.UTF_8);
        String expiredDeletedId = uploadAndExtractId("AUTH", "SYSTEM", "SYSTEM-AUTH-REGISTER", "expired.pdf", pdfBytes);
        String recentDeletedId = uploadAndExtractId("AUTH", "SYSTEM", "SYSTEM-AUTH-REGISTER", "recent.pdf", pdfBytes);
        String activeId = uploadAndExtractId("AUTH", "SYSTEM", "SYSTEM-AUTH-REGISTER", "active.pdf", pdfBytes);

        // Soft-delete two files, then backdate only the first file past the 30-day retention window.
        mvc.perform(delete("/api/v1/dms/files/" + expiredDeletedId)
                        .with(httpBasic("dms-admin", "admin-list-secret")))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/dms/files/" + recentDeletedId)
                        .with(httpBasic("dms-admin", "admin-list-secret")))
                .andExpect(status().isNoContent());

        Instant fortyDaysAgo = Instant.now().minus(Duration.ofDays(40));
        jdbc.update("UPDATE dms.files SET deleted_at = ?, updated_at = ? WHERE id = ?",
                Timestamp.from(fortyDaysAgo), Timestamp.from(fortyDaysAgo), UUID.fromString(expiredDeletedId));

        String expiredRelPath = jdbc.queryForObject(
                "SELECT relative_path FROM dms.files WHERE id = ?", String.class, UUID.fromString(expiredDeletedId));
        String recentRelPath = jdbc.queryForObject(
                "SELECT relative_path FROM dms.files WHERE id = ?", String.class, UUID.fromString(recentDeletedId));

        // Execute retention purge for items deleted more than 30 days ago.
        int purged = fileService.purgeExpiredDeletedFiles(Instant.now().minus(Duration.ofDays(30)), 50);
        assertEquals(1, purged);

        // Expired file must be PURGED in DB, removed from disk, and audited under SYSTEM actor.
        assertEquals("PURGED", jdbc.queryForObject(
                "SELECT status FROM dms.files WHERE id = ?", String.class, UUID.fromString(expiredDeletedId)));
        assertFalse(Files.exists(temporary.resolve("storage").resolve(expiredRelPath)));

        Integer systemAuditCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM dms.audit_events WHERE event_type = 'dms.file.purged' " +
                        "AND actor_type = 'SYSTEM' AND actor_id = 'dms-retention-scheduler' AND target_id = ?",
                Integer.class, expiredDeletedId);
        assertEquals(1, systemAuditCount);

        // Recent DELETED file and ACTIVE file must remain untouched on disk and in DB.
        assertEquals("DELETED", jdbc.queryForObject(
                "SELECT status FROM dms.files WHERE id = ?", String.class, UUID.fromString(recentDeletedId)));
        assertTrue(Files.exists(temporary.resolve("storage").resolve(recentRelPath)));
        assertEquals("ACTIVE", jdbc.queryForObject(
                "SELECT status FROM dms.files WHERE id = ?", String.class, UUID.fromString(activeId)));
    }

    private String uploadAndExtractId(String subsystem, String ownerType, String ownerReference,
                                      String filename, byte[] bytes) throws Exception {
        var result = mvc.perform(multipart("/api/v1/dms/files")
                        .file(new MockMultipartFile("file", filename, "application/pdf", bytes))
                        .param("subsystem", subsystem)
                        .param("ownerType", ownerType)
                        .param("ownerReference", ownerReference)
                        .with(httpBasic("dms-admin", "admin-list-secret")))
                .andExpect(status().isCreated())
                .andReturn();
        var matcher = ID.matcher(result.getResponse().getContentAsString());
        assertTrue(matcher.find());
        return matcher.group(1);
    }
}
