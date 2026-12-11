package com.growthpath.controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PublicMediaHttpTest {
    private static final String DMS_PATH = "/api/v1/dms/files/";
    private static final String AUTHORIZATION = "Basic " + Base64.getEncoder()
            .encodeToString("fixture-user:fixture-password".getBytes(StandardCharsets.UTF_8));
    private static final String SAMPLE = "0123456789";
    private static final UUID VIDEO_ID = UUID.randomUUID();
    private static final UUID COVER_ID = UUID.randomUUID();
    private static final UUID WRONG_OWNER_ID = UUID.randomUUID();
    private static final UUID WRONG_TYPE_ID = UUID.randomUUID();
    private static final UUID DMS_ERROR_ID = UUID.randomUUID();
    private static final HttpServer DMS = startDms();

    @LocalServerPort private int port;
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
    void servesGalleryWithPaginationAndOnlyPublishedVideos() throws Exception {
        long category = category();
        try (var client = HttpClient.newHttpClient()) {
            long first = insert(category, "VIDEO", "PUBLISHED", "Oldest video", VIDEO_ID, null);
            for (int index = 1; index <= 6; index++) {
                insert(category, "VIDEO", "PUBLISHED", "Publication <" + index + ">", VIDEO_ID, COVER_ID);
            }
            insert(category, "VIDEO", "DRAFT", "Private draft", VIDEO_ID, COVER_ID);
            insert(category, "VIDEO", "ARCHIVED", "Archived video", VIDEO_ID, COVER_ID);
            insert(category, "NEWS", "PUBLISHED", "Published news", null, null);

            var gallery = get(client, "/media.html?category=" + category, null);
            assertThat(gallery.statusCode()).isEqualTo(200);
            assertThat(gallery.body()).contains("Publication &lt;6&gt;", "rel=\"next\"", "/cover", "01:05")
                    .doesNotContain("Publication <6>", "Oldest video", "Private draft", "Archived video",
                            "Published news", VIDEO_ID.toString(), COVER_ID.toString());

            var lastPage = get(client, "/media?category=" + category + "&page=999", null);
            assertThat(lastPage.body()).contains("Oldest video", "/media/" + first + "/video", "rel=\"prev\"")
                    .doesNotContain("Publication &lt;6&gt;", "rel=\"next\"");
            assertThat(get(client, "/media?category=-1", null).body()).contains("id=\"media-empty\"");
        } finally {
            deleteCategory(category);
        }
    }

    @Test
    void deliversFullVideoCoverAndSingleByteRangesThroughTheApp() throws Exception {
        long category = category();
        try (var client = HttpClient.newHttpClient()) {
            long id = insert(category, "VIDEO", "PUBLISHED", "Playable video", VIDEO_ID, COVER_ID);
            String path = "/media/" + id + "/video";

            var full = get(client, path, null);
            assertThat(full.statusCode()).isEqualTo(200);
            assertThat(full.body()).isEqualTo(SAMPLE);
            assertThat(full.headers().firstValue("Content-Type")).contains("video/mp4");
            assertThat(full.headers().firstValue("Accept-Ranges")).contains("bytes");
            assertThat(full.headers().firstValue("Cache-Control")).contains("no-store");
            assertThat(full.headers().firstValue("Content-Disposition")).isEmpty();

            var partial = get(client, path, "bytes=-3");
            assertThat(partial.statusCode()).isEqualTo(206);
            assertThat(partial.headers().firstValue("Content-Range")).contains("bytes 7-9/10");
            assertThat(partial.body()).isEqualTo("789");

            for (String invalid : new String[]{"bytes=10-", "bytes=0-1,5-7", "invalid"}) {
                var rejected = get(client, path, invalid);
                assertThat(rejected.statusCode()).isEqualTo(416);
                assertThat(rejected.headers().firstValue("Content-Range")).contains("bytes */10");
            }

            var head = client.send(HttpRequest.newBuilder(uri(path))
                    .method("HEAD", HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(head.statusCode()).isEqualTo(200);
            assertThat(head.headers().firstValue("Content-Length")).contains("10");
            assertThat(head.body()).isEmpty();

            var cover = get(client, "/media/" + id + "/cover", null);
            assertThat(cover.statusCode()).isEqualTo(200);
            assertThat(cover.headers().firstValue("Content-Type")).contains("image/png");
            assertThat(cover.body()).isEqualTo(SAMPLE);
        } finally {
            deleteCategory(category);
        }
    }

    @Test
    void hidesPrivateOrIneligibleFilesAndSanitizesDmsErrors() throws Exception {
        long category = category();
        try (var client = HttpClient.newHttpClient()) {
            long draft = insert(category, "VIDEO", "DRAFT", "Draft", VIDEO_ID, COVER_ID);
            long archived = insert(category, "VIDEO", "ARCHIVED", "Archived", VIDEO_ID, COVER_ID);
            long article = insert(category, "ARTICLE", "PUBLISHED", "Article", null, COVER_ID);
            long otherOwner = insert(category, "VIDEO", "PUBLISHED", "Other owner", WRONG_OWNER_ID, null);
            long wrongCover = insert(category, "VIDEO", "PUBLISHED", "Wrong cover", VIDEO_ID, WRONG_TYPE_ID);
            long failed = insert(category, "VIDEO", "PUBLISHED", "Upstream failure", DMS_ERROR_ID, null);

            for (long id : new long[]{draft, archived, article}) {
                assertThat(get(client, "/media/" + id + "/video", null).statusCode()).isEqualTo(404);
                assertThat(get(client, "/media/" + id + "/cover", null).statusCode()).isEqualTo(404);
            }
            assertThat(get(client, "/media/" + otherOwner + "/video", null).statusCode()).isEqualTo(404);
            assertThat(get(client, "/media/" + wrongCover + "/cover", null).statusCode()).isEqualTo(404);
            assertThat(get(client, "/media/" + otherOwner + "/cover", null).statusCode()).isEqualTo(404);
            var failure = get(client, "/media/" + failed + "/video", null);
            assertThat(failure.statusCode()).isEqualTo(502);
            assertThat(failure.body()).doesNotContain("private upstream detail");
        } finally {
            deleteCategory(category);
        }
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private HttpResponse<String> get(HttpClient client, String path, String range) throws Exception {
        var request = HttpRequest.newBuilder(uri(path)).GET();
        if (range != null) {
            request.header("Range", range);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private long category() {
        return jdbc.queryForObject("INSERT INTO categories(name) VALUES (?) RETURNING id",
                Long.class, UUID.randomUUID().toString());
    }

    private long insert(long category, String type, String status, String title, UUID videoId, UUID coverId) {
        return jdbc.queryForObject("""
                INSERT INTO contents(category_id, content_type, status, title, slug, video_document_id,
                                     cover_document_id, published_at, duration_seconds)
                VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, ?)
                RETURNING id
                """, Long.class, category, type, status, title, UUID.randomUUID().toString(),
                videoId, coverId, "VIDEO".equals(type) ? 65 : null);
    }

    private void deleteCategory(long category) {
        jdbc.update("DELETE FROM contents WHERE category_id = ?", category);
        jdbc.update("DELETE FROM categories WHERE id = ?", category);
    }

    private static HttpServer startDms() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext(DMS_PATH, PublicMediaHttpTest::dmsResponse);
            server.start();
            return server;
        } catch (IOException failure) {
            throw new IllegalStateException("Unable to start the test DMS", failure);
        }
    }

    // Serve the metadata and binary response shapes of the DMS read API.
    private static void dmsResponse(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!AUTHORIZATION.equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                send(exchange, 401, "text/plain", "");
                return;
            }

            var filePath = exchange.getRequestURI().getPath().substring(DMS_PATH.length());
            var id = UUID.fromString(filePath.split("/")[0]);
            if (DMS_ERROR_ID.equals(id)) {
                send(exchange, 503, "text/plain", "private upstream detail");
                return;
            }
            String mimeType = COVER_ID.equals(id) ? "image/png" : WRONG_TYPE_ID.equals(id) ? "image/svg+xml" : "video/mp4";
            if (!filePath.endsWith("/content")) {
                send(exchange, 200, "application/json", """
                        {"id":"%s","subsystem":"TEST_SCOPE","ownerType":"SYSTEM","ownerReference":"%s",
                         "contentType":"%s","sizeBytes":10,"status":"ACTIVE"}
                        """.formatted(id, WRONG_OWNER_ID.equals(id) ? "OTHER" : "SYSTEM-TEST", mimeType));
                return;
            }
            var responseHeaders = exchange.getResponseHeaders();
            responseHeaders.set("Content-Disposition", "attachment; filename=private-name");
            String range = exchange.getRequestHeaders().getFirst("Range");
            if ("bytes=7-9".equals(range)) {
                responseHeaders.set("Content-Range", "bytes 7-9/10");
                send(exchange, 206, mimeType, "789");
            } else {
                send(exchange, 200, mimeType, SAMPLE);
            }
        }
    }

    private static void send(HttpExchange exchange, int status, String mimeType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", mimeType);
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
