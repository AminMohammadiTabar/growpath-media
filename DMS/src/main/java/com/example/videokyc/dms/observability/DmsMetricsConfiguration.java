package com.example.videokyc.dms.observability;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.micrometer.metrics.autoconfigure.MeterRegistryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Micrometer metrics configuration for the DMS service.
 * <p>
 * Keeps local {@link io.micrometer.core.instrument.MeterRegistry} instrumentation active for
 * DMS business observations while {@code io.micrometer.registry.otlp.OtlpMeterRegistry} remains
 * strictly opt-in via {@code management.otlp.metrics.export.enabled}
 * ({@code OTEL_EXPORTER_OTLP_METRICS_ENABLED}, {@code false} by default).
 */
@Configuration(proxyBeanMethods = false)
public class DmsMetricsConfiguration {

    /**
     * Attaches a consistent {@code service} common tag to every active {@link MeterRegistry}
     * (local fallback or OTLP when enabled), without ever recording PII or filesystem paths.
     */
    @Bean
    MeterRegistryCustomizer<MeterRegistry> dmsCommonMetricTags(
            @Value("${spring.application.name:dms}") String serviceName) {
        return registry -> registry.config().commonTags("service", serviceName);
    }
}
