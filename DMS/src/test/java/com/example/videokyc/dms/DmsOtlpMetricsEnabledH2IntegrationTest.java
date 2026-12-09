package com.example.videokyc.dms;

import io.micrometer.registry.otlp.OtlpConfig;
import io.micrometer.registry.otlp.OtlpMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.autoconfigure.export.otlp.OtlpMetricsProperties;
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
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies that {@link OtlpMeterRegistry} is registered and configured properly when explicitly
 * enabled via {@code management.otlp.metrics.export.enabled=true}, and that DMS requests remain
 * fail-open even when the target OTLP Collector endpoint is unreachable.
 */
@SpringBootTest(properties = {
        "dms.security.password=test-only-otlp-enabled-passphrase",
        "management.otlp.metrics.export.enabled=true",
        "management.otlp.metrics.export.url=http://127.0.0.1:49999/v1/metrics",
        "management.otlp.metrics.export.step=30s",
        "management.otlp.metrics.export.connect-timeout=1s",
        "management.otlp.metrics.export.read-timeout=2s"
})
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class DmsOtlpMetricsEnabledH2IntegrationTest {
    @TempDir static Path temporary;
    @Autowired ApplicationContext context;
    @Autowired MockMvc mvc;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry props) {
        // Isolate H2 database and storage root for this test context.
        props.add("spring.datasource.url", () ->
                "jdbc:h2:mem:dms_otlp_enabled;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        props.add("dms.storage.root", () -> temporary.resolve("storage").toString());
    }

    @Test
    void otlpMeterRegistryRegistersWithConfiguredSettingsAndStaysFailOpenWithoutCollector() throws Exception {
        // Verify OtlpMeterRegistry and OtlpConfig beans are created when opted in.
        var registries = context.getBeansOfType(OtlpMeterRegistry.class);
        assertEquals(1, registries.size(), "Exactly one OtlpMeterRegistry must be registered when enabled");
        OtlpMeterRegistry otlpRegistry = registries.values().iterator().next();

        OtlpConfig otlpConfig = context.getBean(OtlpConfig.class);
        assertTrue(otlpConfig.enabled());
        assertEquals("http://127.0.0.1:49999/v1/metrics", otlpConfig.url());
        assertEquals(Duration.ofSeconds(30), otlpConfig.step());
        assertEquals("video-identity-verification", otlpConfig.resourceAttributes().get("service.namespace"));
        assertEquals("dms", otlpConfig.resourceAttributes().get("service.name"));

        // Timeout settings are bound to OtlpMetricsProperties for JdkClientHttpSender.
        OtlpMetricsProperties metricsProperties = context.getBean(OtlpMetricsProperties.class);
        assertEquals(Duration.ofSeconds(1), metricsProperties.getConnectTimeout());
        assertEquals(Duration.ofSeconds(2), metricsProperties.getReadTimeout());

        // Confirm business upload and health checks succeed even with no Collector listening on 49999.
        byte[] pdfBytes = "%PDF-1.7\notlp-enabled-sample\n%%EOF\n".getBytes(StandardCharsets.UTF_8);
        mvc.perform(multipart("/api/v1/dms/files")
                        .file(new MockMultipartFile("file", "sample.pdf", "application/pdf", pdfBytes))
                        .param("subsystem", "AUTH")
                        .param("ownerType", "USER")
                        .param("ownerReference", UUID.randomUUID().toString())
                        .with(httpBasic("dms-admin", "test-only-otlp-enabled-passphrase")))
                .andExpect(status().isCreated());

        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        // Confirm DMS observation metrics and common service tag are recorded in OtlpMeterRegistry.
        var uploadTimer = otlpRegistry.find("dms.file.upload")
                .tag("service", "dms")
                .tag("subsystem", "AUTH")
                .timer();
        assertNotNull(uploadTimer, "OtlpMeterRegistry should capture dms.file.upload with common service tag");
        assertEquals(1L, uploadTimer.count());
    }
}
