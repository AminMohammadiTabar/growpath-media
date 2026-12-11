package com.growthpath.client.dms;

import com.growthpath.config.DmsProperties;
import com.growthpath.dto.response.DmsFileMetadataResponse;
import com.growthpath.dto.response.DmsFilePage;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Reads DMS metadata and streams verified media from the configured service. */
@Component
@EnableConfigurationProperties(DmsProperties.class)
public class DmsFileClient {

    private final DmsProperties settings;
    private final RestClient client;
    private final RestClient uploadClient;

    /** Builds a bounded HTTP client for the configured DMS service origin. */
    public DmsFileClient(DmsProperties settings) {
        this.settings = settings;
        var http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        var readFactory = new JdkClientHttpRequestFactory(http);
        readFactory.setReadTimeout(Duration.ofSeconds(5));
        var uploadFactory = new JdkClientHttpRequestFactory(http);
        uploadFactory.setReadTimeout(Duration.ofMinutes(2));

        var builder = RestClient.builder();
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
        client = builder.clone().requestFactory(readFactory).build();
        uploadClient = builder.requestFactory(uploadFactory).build();
    }

    /**
     * Requires an active, nonempty MP4 under the configured DMS subsystem and owner.
     *
     * @throws IllegalArgumentException for an absent or ineligible file
     * @throws IllegalStateException if the metadata service cannot be checked
     */
    public void requirePublishableVideo(UUID fileId) {
        requireEligibleFile(fileId, Set.of("video/mp4"));
    }

    /**
     * Looks up a file and checks its identity, active status, size, ownership scope and media type.
     *
     * @throws IllegalArgumentException for a missing or ineligible file
     * @throws IllegalStateException if the metadata service cannot be checked
     */
    public DmsFileMetadataResponse requireEligibleFile(UUID fileId, Set<String> contentTypes) {
        if (fileId == null) {
            throw new IllegalArgumentException("No file is referenced.");
        }
        if (!settings.configured()) {
            throw new IllegalStateException("DMS publication verification is not configured.");
        }

        DmsFileMetadataResponse file;
        try {
            var response = client.get()
                    .uri("/api/v1/dms/files/{id}", fileId)
                    .headers(headers -> headers.setBasicAuth(settings.username(), settings.password()))
                    .retrieve()
                    .toEntity(DmsFileMetadataResponse.class);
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

        if (file == null || !fileId.equals(file.id()) || !eligible(file, contentTypes)) {
            throw new IllegalArgumentException("DMS did not return an eligible file.");
        }
        return file;
    }

    /** Verifies metadata scope and media type consistently for individual files and listing results. */
    public boolean eligible(DmsFileMetadataResponse file, Set<String> contentTypes) {
        return file != null && file.id() != null
                && settings.subsystem().equals(file.subsystem())
                && settings.ownerType().equals(file.ownerType())
                && settings.ownerReference().equals(file.ownerReference())
                && "ACTIVE".equals(file.status()) && file.contentType() != null
                && contentTypes.contains(file.contentType().toLowerCase(Locale.ROOT))
                && file.sizeBytes() > 0;
    }

    /** Fetches one page of the configured owner's active files. */
    public DmsFilePage listActive(int page) {
        if (!settings.configured()) {
            throw new IllegalStateException("DMS is not configured.");
        }
        return client.get().uri(uri -> uri.path("/api/v1/dms/files")
                        .queryParam("subsystem", settings.subsystem()).queryParam("ownerType", settings.ownerType())
                        .queryParam("ownerReference", settings.ownerReference()).queryParam("status", "ACTIVE")
                        .queryParam("page", page).queryParam("size", 100).build())
                .headers(headers -> headers.setBasicAuth(settings.username(), settings.password()))
                .exchange((request, response) -> {
                    if (response.getStatusCode().value() != 200) {
                        throw new IllegalStateException("DMS listing failed.");
                    }
                    var listing = response.bodyTo(DmsFilePage.class);
                    if (listing == null || listing.items() == null || listing.page() != page) {
                        throw new IllegalStateException("DMS returned an invalid page.");
                    }
                    return listing;
                });
    }

    /** Streams the incoming multipart file to DMS and returns confirmed metadata. */
    public DmsFileMetadataResponse upload(MultipartFile file) {
        if (!settings.configured()) {
            throw new IllegalStateException("DMS is not configured.");
        }
        var body = new LinkedMultiValueMap<String, Object>();
        body.add("subsystem", settings.subsystem());
        body.add("ownerType", settings.ownerType());
        body.add("ownerReference", settings.ownerReference());
        body.add("file", file.getResource());
        return uploadClient.post().uri("/api/v1/dms/files")
                .headers(headers -> headers.setBasicAuth(settings.username(), settings.password()))
                .contentType(MediaType.MULTIPART_FORM_DATA).body(body)
                .exchange((request, response) -> {
                    int status = response.getStatusCode().value();
                    if (status == 400 || status == 413 || status == 415) {
                        throw new ResponseStatusException(HttpStatus.valueOf(status));
                    }
                    if (status != 201) {
                        throw new IllegalStateException("DMS upload failed.");
                    }
                    var metadata = response.bodyTo(DmsFileMetadataResponse.class);
                    if (metadata == null) {
                        throw new IllegalStateException("DMS returned no upload metadata.");
                    }
                    return metadata;
                });
    }

    /** Streams bytes within the HTTP exchange so the upstream body stays open during transfer. */
    public void streamContent(DmsFileMetadataResponse file, ByteRange range, HttpServletResponse target) {
        var download = client.get().uri("/api/v1/dms/files/{id}/content", file.id())
                .headers(headers -> {
                    headers.setBasicAuth(settings.username(), settings.password());
                    if (range != null) {
                        headers.set(HttpHeaders.RANGE, "bytes=" + range.start() + "-" + range.end());
                    }
                });
        download.exchange((request, response) -> {
            int status = response.getStatusCode().value();
            if (status == 404) {
                throw new IllegalArgumentException("File no longer available.");
            }
            var headers = response.getHeaders();
            boolean partial = status == 206 && range != null
                    && range.contentRange().equals(headers.getFirst(HttpHeaders.CONTENT_RANGE));
            long length = partial ? range.end() - range.start() + 1 : file.sizeBytes();
            long upstreamLength = headers.getContentLength();
            if ((!partial && status != 200) || headers.getContentType() == null
                    || !file.contentType().equalsIgnoreCase(headers.getContentType().toString())
                    || (upstreamLength != length && !(partial && upstreamLength == -1))) {
                throw new IllegalStateException("Unexpected DMS content response.");
            }

            // Forward only verified media headers. DMS filenames and authentication stay internal.
            target.setStatus(status);
            target.setContentType(file.contentType());
            target.setContentLengthLong(length);
            if (partial) {
                target.setHeader(HttpHeaders.CONTENT_RANGE, range.contentRange());
            } else if (range != null) {
                target.setHeader(HttpHeaders.ACCEPT_RANGES, "none");
            }
            // Bound chunked transfers by the length verified against DMS metadata.
            long copied = StreamUtils.copyRange(response.getBody(), target.getOutputStream(), 0, length - 1);
            if (copied != length) {
                throw new IllegalStateException("Incomplete DMS content response.");
            }
            return null;
        });
    }

    /** Inclusive offsets of a single range, normalized against the verified file size. */
    public record ByteRange(long start, long end, long size) {
        private String contentRange() {
            return "bytes " + start + "-" + end + "/" + size;
        }
    }
}
