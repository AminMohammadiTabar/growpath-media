package com.growthpath.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;

/** Verifies publication eligibility through the existing DMS metadata API. */
@Component
@EnableConfigurationProperties(DmsVideoPublicationCheck.Settings.class)
public class DmsVideoPublicationCheck {

    private final Settings settings;
    private final RestClient client;

    /** Builds a bounded HTTP client for the configured DMS service origin. */
    public DmsVideoPublicationCheck(Settings settings) {
        this.settings = settings;
        var requestFactory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build());
        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        var builder = RestClient.builder().requestFactory(requestFactory);
        if (StringUtils.hasText(settings.baseUrl())) {
            URI baseUrl = URI.create(settings.baseUrl());
            boolean localHttp = "http".equalsIgnoreCase(baseUrl.getScheme())
                    && ("localhost".equalsIgnoreCase(baseUrl.getHost()) || "127.0.0.1".equals(baseUrl.getHost()));
            if (baseUrl.getHost() == null || baseUrl.getUserInfo() != null
                    || baseUrl.getQuery() != null || baseUrl.getFragment() != null
                    || (!localHttp && !"https".equalsIgnoreCase(baseUrl.getScheme()))) {
                throw new IllegalArgumentException("DMS requires an HTTPS URL or a loopback HTTP URL without credentials.");
            }
            builder.baseUrl(baseUrl.toString());
        }
        client = builder.build();
    }

    /**
     * Requires an active, nonempty MP4 under the configured DMS subsystem and owner.
     *
     * @throws IllegalArgumentException for an absent or ineligible file
     * @throws IllegalStateException if the metadata service cannot be checked
     */
    public void requirePublishableVideo(UUID fileId) {
        if (!settings.configured()) {
            throw new IllegalStateException("DMS publication verification is not configured.");
        }

        Metadata file;
        try {
            var response = client.get()
                    .uri("/api/v1/dms/files/{id}", fileId)
                    .headers(headers -> headers.setBasicAuth(settings.username(), settings.password()))
                    .retrieve()
                    .toEntity(Metadata.class);
            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new IllegalStateException("DMS video metadata could not be verified.");
            }
            file = response.getBody();
        } catch (RestClientResponseException error) {
            if (error.getStatusCode().value() == 404) {
                throw new IllegalArgumentException("The video file was not found in DMS.");
            }
            // Upstream bodies can include private metadata and are unsuitable for user-facing errors.
            throw new IllegalStateException("DMS video metadata could not be verified.");
        } catch (RestClientException error) {
            throw new IllegalStateException("DMS video metadata could not be verified.");
        }

        if (file == null || !fileId.equals(file.id())
                || !settings.subsystem().equals(file.subsystem())
                || !settings.ownerType().equals(file.ownerType())
                || !settings.ownerReference().equals(file.ownerReference())
                || !"ACTIVE".equals(file.status()) || !"video/mp4".equalsIgnoreCase(file.contentType())
                || file.sizeBytes() <= 0) {
            throw new IllegalArgumentException("DMS did not return an eligible MP4 video for publication.");
        }
    }

    /** Connection and exact ownership scope for the publication metadata check. */
    @ConfigurationProperties("growthpath.dms")
    public record Settings(String baseUrl, String username, String password, String subsystem,
                           String ownerType, String ownerReference) {

        private boolean configured() {
            return StringUtils.hasText(baseUrl) && StringUtils.hasText(username) && StringUtils.hasText(password)
                    && StringUtils.hasText(subsystem) && StringUtils.hasText(ownerType)
                    && StringUtils.hasText(ownerReference);
        }

        @Override
        public String toString() {
            return "DmsVideoPublicationCheck.Settings";
        }
    }

    private record Metadata(UUID id, String subsystem, String ownerType, String ownerReference,
                            String contentType, long sizeBytes, String status) {
    }
}
