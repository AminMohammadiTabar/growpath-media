package com.growthpath.service;

import com.growthpath.domain.entity.Category;
import com.growthpath.domain.entity.Content;
import com.growthpath.domain.entity.Content.ContentStatus;
import com.growthpath.domain.entity.Content.ContentType;
import com.growthpath.domain.repository.CategoryRepository;
import com.growthpath.domain.repository.ContentRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Exercises the publication transaction using PostgreSQL and a local stub of the actual DMS metadata route. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class ContentPublicationServiceTest {

    private static final UUID VIDEO_ID = UUID.randomUUID();
    private static final String VIDEO_PATH = "/api/v1/dms/files/" + VIDEO_ID;
    private static final String BASIC_AUTH = "Basic " + Base64.getEncoder()
            .encodeToString("fixture-user:fixture-password".getBytes(StandardCharsets.UTF_8));
    private static final AtomicReference<MetadataResponse> RESPONSE = new AtomicReference<>();
    private static final HttpServer DMS = startDms();

    @Autowired private CategoryRepository categories;
    @Autowired private ContentRepository contents;
    @Autowired private ContentPublicationService publication;
    @Autowired private JdbcTemplate jdbc;

    @DynamicPropertySource
    static void dmsProperties(DynamicPropertyRegistry registry) {
        registry.add("growthpath.dms.base-url", () -> "http://127.0.0.1:" + DMS.getAddress().getPort());
        registry.add("growthpath.dms.username", () -> "fixture-user");
        registry.add("growthpath.dms.password", () -> "fixture-password");
        registry.add("growthpath.dms.subsystem", () -> "TEST_SCOPE");
        registry.add("growthpath.dms.owner-type", () -> "SYSTEM");
        registry.add("growthpath.dms.owner-reference", () -> "SYSTEM-TEST");
    }

    @AfterAll
    static void stopDms() {
        DMS.stop(0);
    }

    @Test
    void publishesEligibleVideoAndPreservesItsFirstPublicationDate() {
        RESPONSE.set(metadata("ACTIVE", "video/mp4", "SYSTEM-TEST", 1024));
        Content video = saveVideo(VIDEO_ID);
        UUID actor = UUID.randomUUID();

        publication.publish(video.getId(), actor);
        contents.flush();
        var firstPublication = video.getPublishedAt();

        assertThat(firstPublication).isNotNull();
        assertThat(video.getUpdatedBy()).isEqualTo(actor);
        assertThat(jdbc.queryForObject("SELECT status FROM contents WHERE id = ?", String.class, video.getId()))
                .isEqualTo("PUBLISHED");

        video.setStatus(ContentStatus.ARCHIVED);
        contents.flush();
        publication.publish(video.getId(), actor);

        assertThat(video.getStatus()).isEqualTo(ContentStatus.PUBLISHED);
        assertThat(video.getPublishedAt()).isEqualTo(firstPublication);
    }

    @Test
    void rejectsVideoWithoutReference() {
        Content video = saveVideo(null);

        assertThatThrownBy(() -> publication.publish(video.getId(), UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("required");
        assertThat(video.getStatus()).isEqualTo(ContentStatus.DRAFT);
        assertThat(video.getPublishedAt()).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "DELETED,video/mp4,SYSTEM-TEST,1024",
            "ACTIVE,image/png,SYSTEM-TEST,1024",
            "ACTIVE,video/mp4,SYSTEM-ELSEWHERE,1024",
            "ACTIVE,video/mp4,SYSTEM-TEST,0"
    })
    void rejectsIneligibleDmsMetadata(String status, String mimeType, String owner, long size) {
        RESPONSE.set(metadata(status, mimeType, owner, size));
        Content video = saveVideo(VIDEO_ID);

        assertThatThrownBy(() -> publication.publish(video.getId(), UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("eligible");
        assertThat(video.getStatus()).isEqualTo(ContentStatus.DRAFT);
        assertThat(video.getPublishedAt()).isNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {403, 404, 503})
    void keepsDraftWhenDmsCannotVerifyFile(int status) {
        RESPONSE.set(new MetadataResponse(status, "{\"internal\":\"private upstream detail\"}"));
        Content video = saveVideo(VIDEO_ID);

        Class<? extends RuntimeException> expected = status == 404
                ? IllegalArgumentException.class : IllegalStateException.class;
        assertThatThrownBy(() -> publication.publish(video.getId(), UUID.randomUUID()))
                .isInstanceOf(expected).hasMessageNotContaining("private upstream detail");
        assertThat(video.getStatus()).isEqualTo(ContentStatus.DRAFT);
        assertThat(video.getPublishedAt()).isNull();
    }

    private Content saveVideo(UUID fileId) {
        Category category = new Category();
        category.setName(UUID.randomUUID().toString());
        categories.save(category);

        Content content = new Content();
        content.setCategory(category);
        content.setContentType(ContentType.VIDEO);
        content.setTitle("Video for publication");
        content.setSlug(UUID.randomUUID().toString());
        content.setVideoDocumentId(fileId);
        return contents.save(content);
    }

    private static MetadataResponse metadata(String status, String mimeType, String owner, long size) {
        return new MetadataResponse(200, """
                {"id":"%s","subsystem":"TEST_SCOPE","ownerType":"SYSTEM","ownerReference":"%s",
                 "originalFilename":"fixture.mp4","contentType":"%s","sizeBytes":%d,"status":"%s"}
                """.formatted(VIDEO_ID, owner, mimeType, size, status));
    }

    private static HttpServer startDms() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext(VIDEO_PATH, exchange -> {
                try (exchange) {
                    if (!"GET".equals(exchange.getRequestMethod()) || !VIDEO_PATH.equals(exchange.getRequestURI().getPath())
                            || !BASIC_AUTH.equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                        exchange.sendResponseHeaders(401, -1);
                        return;
                    }
                    MetadataResponse response = RESPONSE.get();
                    byte[] body = response.body().getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(response.status(), body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException error) {
            throw new ExceptionInInitializerError(error);
        }
    }

    private record MetadataResponse(int status, String body) {}
}
