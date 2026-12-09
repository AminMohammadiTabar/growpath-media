package com.example.videokyc.dms;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests verifying anonymous Actuator health/probe exposure, strict security boundaries
 * on non-GET health methods and sensitive Actuator endpoints, and graceful shutdown defaults.
 */
@SpringBootTest(properties = "dms.security.password=test-only-health-probe-passphrase")
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class DmsHealthAndShutdownH2IntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired Environment environment;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry props) {
        props.add("spring.datasource.url", () ->
                "jdbc:h2:mem:dms_health_probes;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
    }

    @Test
    void healthAndProbesArePublicWithoutExposingDetails() throws Exception {
        for (String path : new String[]{"/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness"}) {
            mvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(header().exists("X-Request-ID"))
                    .andExpect(jsonPath("$.status").value("UP"))
                    .andExpect(jsonPath("$.components").doesNotExist())
                    .andExpect(jsonPath("$.details").doesNotExist());
        }
    }

    @Test
    void nonGetHealthMethodsOtherActuatorsAndBusinessRoutesRemainProtected() throws Exception {
        // Only GET on health probes is permitAll; mutations and other endpoints must still require auth.
        mvc.perform(post("/actuator/health")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/info")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/dms/files/" + UUID.randomUUID())).andExpect(status().isUnauthorized());
    }

    @Test
    void gracefulShutdownAndProbeDefaultsAreConfigured() {
        assertEquals("graceful", environment.getProperty("server.shutdown"));
        assertEquals("30s", environment.getProperty("spring.lifecycle.timeout-per-shutdown-phase"));
        assertEquals("never", environment.getProperty("management.endpoint.health.show-details"));
        assertEquals("true", environment.getProperty("management.endpoint.health.probes.enabled"));
        assertEquals("false", environment.getProperty("management.otlp.metrics.export.enabled"));
        assertEquals("1m", environment.getProperty("management.otlp.metrics.export.step"));
    }
}
