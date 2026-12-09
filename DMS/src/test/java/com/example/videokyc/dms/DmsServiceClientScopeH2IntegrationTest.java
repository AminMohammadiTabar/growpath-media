package com.example.videokyc.dms;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "dms.security.password=admin-local-password",
        "dms.security.auth-service.username=auth-service",
        "dms.security.auth-service.password=service-local-password",
        "dms.security.service-clients.billing.username=billing-service",
        "dms.security.service-clients.billing.password=billing-local-password",
        "dms.security.service-clients.billing.allowed-subsystems=BILLING",
        "dms.security.service-clients.billing.allowed-owner-types=USER,SYSTEM",
        "dms.security.service-clients.billing.allow-metadata-read=true",
        "dms.security.service-clients.billing.allow-delete=true",
        "dms.security.service-clients.billing.allow-purge=false",
        "dms.security.service-clients.archive.username=archive-service",
        "dms.security.service-clients.archive.password=archive-local-password",
        "dms.security.service-clients.archive.allowed-subsystems=ARCHIVE",
        "dms.security.service-clients.archive.allowed-owner-types=USER",
        "dms.security.service-clients.archive.allow-metadata-read=false",
        "dms.security.service-clients.archive.allow-delete=false",
        "dms.security.service-clients.archive.allow-purge=false"
})
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class DmsServiceClientScopeH2IntegrationTest {
    private static final Pattern ID = Pattern.compile("\"id\":\"([^\"]+)\"");
    @TempDir static Path temp;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () ->
                "jdbc:h2:mem:dms_multi_client_scope;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        registry.add("dms.storage.root", () -> temp.resolve("files").toString());
    }

    @Test
    void configuredServiceClientsAreIsolatedBySubsystemOwnerAndOperation() throws Exception {
        byte[] pdfBytes = "%PDF-1.7\ninvoice\n%%EOF\n".getBytes(StandardCharsets.UTF_8);
        String userId = UUID.randomUUID().toString();

        var createdBilling = mvc.perform(multipart("/api/v1/dms/files")
                        .file(new MockMultipartFile("file", "invoice.pdf", "application/pdf", pdfBytes))
                        .param("subsystem", "billing")
                        .param("ownerType", "SYSTEM")
                        .param("ownerReference", "SYSTEM-BILLING-BATCH")
                        .with(httpBasic("billing-service", "billing-local-password")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subsystem").value("BILLING"))
                .andReturn();
        var matcher = ID.matcher(createdBilling.getResponse().getContentAsString());
        assertTrue(matcher.find());
        String billingFileId = matcher.group(1);

        // Allowed operations for billing-service
        mvc.perform(get("/api/v1/dms/files/" + billingFileId)
                        .with(httpBasic("billing-service", "billing-local-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subsystem").value("BILLING"));
        mvc.perform(get("/api/v1/dms/files/" + billingFileId + "/content")
                        .with(httpBasic("billing-service", "billing-local-password")))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pdfBytes));

        // Disallowed operations or cross-subsystem access for billing-service
        mvc.perform(post("/api/v1/dms/files/" + billingFileId + "/purge")
                        .with(httpBasic("billing-service", "billing-local-password")))
                .andExpect(status().isForbidden());
        mvc.perform(multipart("/api/v1/dms/files")
                        .file(new MockMultipartFile("file", "invoice.pdf", "application/pdf", pdfBytes))
                        .param("subsystem", "AUTH")
                        .param("ownerType", "USER")
                        .param("ownerReference", userId)
                        .with(httpBasic("billing-service", "billing-local-password")))
                .andExpect(status().isForbidden());

        // Cross-client isolation: archive-service and auth-service cannot touch BILLING files
        mvc.perform(get("/api/v1/dms/files/" + billingFileId + "/content")
                        .with(httpBasic("archive-service", "archive-local-password")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/dms/files/" + billingFileId)
                        .with(httpBasic("archive-service", "archive-local-password")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/dms/files/" + billingFileId + "/content")
                        .with(httpBasic("auth-service", "service-local-password")))
                .andExpect(status().isForbidden());

        // archive-service restrictions on its own subsystem
        mvc.perform(multipart("/api/v1/dms/files")
                        .file(new MockMultipartFile("file", "archive.pdf", "application/pdf", pdfBytes))
                        .param("subsystem", "ARCHIVE")
                        .param("ownerType", "SYSTEM")
                        .param("ownerReference", "SYSTEM-ARCHIVE-JOB")
                        .with(httpBasic("archive-service", "archive-local-password")))
                .andExpect(status().isForbidden());

        var createdArchive = mvc.perform(multipart("/api/v1/dms/files")
                        .file(new MockMultipartFile("file", "archive.pdf", "application/pdf", pdfBytes))
                        .param("subsystem", "ARCHIVE")
                        .param("ownerType", "USER")
                        .param("ownerReference", userId)
                        .with(httpBasic("archive-service", "archive-local-password")))
                .andExpect(status().isCreated())
                .andReturn();
        var archiveMatcher = ID.matcher(createdArchive.getResponse().getContentAsString());
        assertTrue(archiveMatcher.find());
        String archiveFileId = archiveMatcher.group(1);

        mvc.perform(get("/api/v1/dms/files/" + archiveFileId)
                        .with(httpBasic("archive-service", "archive-local-password")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/dms/files/" + archiveFileId)
                        .with(httpBasic("archive-service", "archive-local-password")))
                .andExpect(status().isForbidden());

        // billing-service can soft-delete its own file, and audit captures SERVICE actor
        mvc.perform(delete("/api/v1/dms/files/" + billingFileId)
                        .with(httpBasic("billing-service", "billing-local-password")))
                .andExpect(status().isNoContent());

        Integer uploadedByBilling = jdbc.queryForObject(
                "SELECT count(*) FROM dms.audit_events WHERE event_type = ? AND actor_type = ? AND actor_id = ?",
                Integer.class, "dms.file.uploaded", "SERVICE", "billing-service");
        assertEquals(1, uploadedByBilling);
    }
}
