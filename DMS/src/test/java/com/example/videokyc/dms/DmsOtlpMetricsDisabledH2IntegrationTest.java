package com.example.videokyc.dms;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.registry.otlp.OtlpConfig;
import io.micrometer.registry.otlp.OtlpMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies that OTLP metrics export ({@link OtlpMeterRegistry}) is disabled by default in DMS.
 * <p>
 * When {@code OTEL_EXPORTER_OTLP_METRICS_ENABLED} is not enabled, no {@link OtlpMeterRegistry}
 * bean should be created and no background OTLP push attempts should occur, while local
 * Micrometer instrumentation and business endpoints continue operating normally.
 */
@SpringBootTest(properties = "dms.security.password=test-only-otlp-disabled-passphrase")
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class DmsOtlpMetricsDisabledH2IntegrationTest {
    @TempDir static Path temporary;
    @Autowired ApplicationContext context;
    @Autowired MeterRegistry meterRegistry;
    @Autowired MockMvc mvc;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry props) {
        // Isolate H2 database and storage root for this test context.
        props.add("spring.datasource.url", () ->
                "jdbc:h2:mem:dms_otlp_disabled;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        props.add("dms.storage.root", () -> temporary.resolve("storage").toString());
    }

    @Test
    void otlpMeterRegistryIsAbsentByDefaultWhileLocalMetricsAndApiWork() throws Exception {
        // Verify OTLP metrics auto-configuration stays inactive by default.
        assertTrue(context.getBeansOfType(OtlpMeterRegistry.class).isEmpty(),
                "OtlpMeterRegistry must not be registered when OTLP metrics export is disabled");
        assertTrue(context.getBeansOfType(OtlpConfig.class).isEmpty(),
                "OtlpConfig must not be registered when OTLP metrics export is disabled");
        assertNotNull(meterRegistry, "Fallback local MeterRegistry must still be available");

        // Trigger a real DMS upload observation and confirm health/business routes work normally.
        byte[] pdfBytes = "%PDF-1.7\notlp-disabled-sample\n%%EOF\n".getBytes(StandardCharsets.UTF_8);
        mvc.perform(multipart("/api/v1/dms/files")
                        .file(new MockMultipartFile("file", "sample.pdf", "application/pdf", pdfBytes))
                        .param("subsystem", "AUTH")
                        .param("ownerType", "USER")
                        .param("ownerReference", UUID.randomUUID().toString())
                        .with(httpBasic("dms-admin", "test-only-otlp-disabled-passphrase")))
                .andExpect(status().isCreated());

        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        // Confirm common service tag and business observation timer are recorded locally.
        var uploadTimer = meterRegistry.find("dms.file.upload")
                .tag("service", "dms")
                .tag("subsystem", "AUTH")
                .timer();
        assertNotNull(uploadTimer, "Local MeterRegistry should record dms.file.upload with common service tag");
        assertEquals(1L, uploadTimer.count());
    }
}
