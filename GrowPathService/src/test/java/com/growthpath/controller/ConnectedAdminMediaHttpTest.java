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
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Exercises both connected admin controllers against PostgreSQL and the Auth and DMS HTTP contracts. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "growthpath.admin-media.enabled=true")
class ConnectedAdminMediaHttpTest {
    private static final UUID UUID_VIDEO = UUID.randomUUID();
    private static final UUID UUID_ACTOR = UUID.randomUUID();
    private static final String FILES = "/api/v1/dms/files";
    private static final AtomicBoolean UPLOADED = new AtomicBoolean();
    private static final HttpServer UPSTREAM = start();
    private static final Pattern CSRF = Pattern.compile("data-csrf=\"([^\"]+)\"");

    @LocalServerPort private int port;
    @Autowired private JdbcTemplate jdbc;

    @DynamicPropertySource
    static void upstream(DynamicPropertyRegistry registry) {
        String origin = "http://127.0.0.1:" + UPSTREAM.getAddress().getPort();
        registry.add("growthpath.auth.base-url", () -> origin);
        registry.add("growthpath.dms.base-url", () -> origin);
        registry.add("growthpath.dms.username", () -> "library-fixture");
        registry.add("growthpath.dms.password", () -> "library-fixture-password");
        registry.add("growthpath.dms.subsystem", () -> "GROWTH_PATH");
        registry.add("growthpath.dms.owner-type", () -> "SYSTEM");
        registry.add("growthpath.dms.owner-reference", () -> "SYSTEM-LIBRARY");
    }

    @AfterAll
    static void stop() {
        UPSTREAM.stop(0);
    }

    @Test
    void rejectsRequestsWithoutAdminSessionAndWritesWithoutCsrf() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            assertThat(get(client, "/admin/media", "", "").statusCode()).isEqualTo(401);
            assertThat(get(client, "/admin/videos", "member", "").statusCode()).isEqualTo(403);
            assertThat(get(client, "/admin/media/" + UUID_VIDEO + "/content", "", "").statusCode()).isEqualTo(401);
            assertThat(post(client, "/admin/videos/categories", "", Map.of("name", "forged")).statusCode()).isEqualTo(403);
        }
    }

    @Test
    void uploadsSelectsPublishesAndArchivesAVideo() throws Exception {
        UPLOADED.set(false);
        String categoryName = UUID.randomUUID().toString();
        try (var client = HttpClient.newHttpClient()) {
            var library = get(client, "/admin/media", "admin", "");
            assertThat(library.statusCode()).isEqualTo(200);
            String cookie = library.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];
            assertThat(cookie).startsWith("GROWTHPATH_SESSION=");
            var token = CSRF.matcher(library.body());
            assertThat(token.find()).isTrue();
            String csrf = token.group(1);

            String body = """
                    --fixture-boundary
                    Content-Disposition: form-data; name="file"; filename="demo.mp4"
                    Content-Type: video/mp4

                    0123456789
                    --fixture-boundary--
                    """.replace("\n", "\r\n");
            var upload = HttpRequest.newBuilder(uri("/admin/media/upload"))
                    .header("Cookie", "JSESSIONID=admin; " + cookie)
                    .header("X-GrowthPath-CSRF", csrf)
                    .header("Content-Type", "multipart/form-data; boundary=fixture-boundary")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            assertThat(client.send(upload, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(201);
            assertThat(get(client, "/admin/media", "admin", cookie).body()).contains(UUID_VIDEO.toString(), "demo.mp4");
            assertThat(get(client, "/admin/videos/create", "admin", cookie).body()).contains(UUID_VIDEO.toString());
            assertThat(post(client, "/admin/videos/categories", cookie,
                    Map.of("_csrf", csrf, "name", categoryName)).statusCode()).isEqualTo(302);
            long category = jdbc.queryForObject("SELECT id FROM categories WHERE name = ?", Long.class, categoryName);

            var fields = new java.util.HashMap<>(Map.of("_csrf", csrf, "title", "Connected video", "id", "0",
                    "status", "PUBLISHED", "category", Long.toString(category), "duration", "1"));
            fields.put("videoKey", UUID.randomUUID().toString());
            assertThat(post(client, "/admin/videos/save", cookie, fields).statusCode()).isEqualTo(302);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM contents WHERE category_id = ?", Long.class, category)).isZero();

            fields.put("videoKey", UUID_VIDEO.toString());
            assertThat(post(client, "/admin/videos/save", cookie, fields).statusCode()).isEqualTo(302);
            long videoId = jdbc.queryForObject("SELECT id FROM contents WHERE category_id = ?", Long.class, category);
            assertThat(jdbc.queryForObject("SELECT created_by FROM contents WHERE id = ?", UUID.class, videoId))
                    .isEqualTo(UUID_ACTOR);
            assertThat(get(client, "/admin/videos", "admin", cookie).body()).contains("Connected video");
            var preview = get(client, "/admin/videos/" + videoId + "/preview", "admin", cookie);
            assertThat(preview.statusCode()).isEqualTo(200);
            assertThat(preview.body()).contains("id=\"saved-video\"", "/admin/media/" + UUID_VIDEO + "/content");
            assertThat(get(client, "/media?category=" + category, "", "").body()).contains("Connected video");
            assertThat(get(client, "/media/" + videoId + "/video", "", "").body()).isEqualTo("0123456789");

            assertThat(post(client, "/admin/videos/" + videoId + "/action", cookie,
                    Map.of("_csrf", csrf, "action", "archive")).statusCode()).isEqualTo(302);
            assertThat(get(client, "/media/" + videoId + "/video", "", "").statusCode()).isEqualTo(404);
            assertThat(get(client, "/admin/media/" + UUID_VIDEO + "/content", "admin", cookie).body())
                    .isEqualTo("0123456789");
        } finally {
            jdbc.update("DELETE FROM contents WHERE category_id IN (SELECT id FROM categories WHERE name = ?)", categoryName);
            jdbc.update("DELETE FROM categories WHERE name = ?", categoryName);
        }
    }

    private HttpResponse<String> get(HttpClient client, String path, String session, String cookie) throws Exception {
        var request = HttpRequest.newBuilder(uri(path)).GET();
        if (!session.isEmpty()) request.header("Cookie", "JSESSIONID=" + session + (cookie.isEmpty() ? "" : "; " + cookie));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(HttpClient client, String path, String cookie, Map<String, String> fields) throws Exception {
        var form = fields.entrySet().stream().map(entry -> entry.getKey() + "="
                + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8)).collect(Collectors.joining("&"));
        var request = HttpRequest.newBuilder(uri(path)).header("Cookie", "JSESSIONID=admin" + (cookie.isEmpty() ? "" : "; " + cookie))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) { return URI.create("http://127.0.0.1:" + port + path); }

    private static HttpServer start() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/api/v1/auth/me", ConnectedAdminMediaHttpTest::auth);
            server.createContext(FILES, ConnectedAdminMediaHttpTest::dms);
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException("Could not start upstream HTTP fixtures.", e);
        }
    }

    private static void auth(HttpExchange request) throws IOException {
        try (request) {
            String cookie = request.getRequestHeaders().getFirst("Cookie");
            if ("JSESSIONID=admin".equals(cookie) || "JSESSIONID=member".equals(cookie)) {
                String role = "JSESSIONID=admin".equals(cookie) ? "ROLE_ADMIN" : "ROLE_USER";
                send(request, 200, "application/json", "{\"id\":\"" + UUID_ACTOR + "\",\"roles\":[\"" + role + "\"]}");
            } else {
                send(request, 401, "text/plain", "Unauthenticated");
            }
        }
    }

    private static void dms(HttpExchange request) throws IOException {
        try (request) {
            String expected = "Basic " + Base64.getEncoder().encodeToString(
                    "library-fixture:library-fixture-password".getBytes(StandardCharsets.UTF_8));
            if (!expected.equals(request.getRequestHeaders().getFirst("Authorization"))) {
                send(request, 401, "text/plain", "Unauthenticated");
                return;
            }
            String metadata = """
                    {"id":"%s","subsystem":"GROWTH_PATH","ownerType":"SYSTEM","ownerReference":"SYSTEM-LIBRARY",
                    "originalFilename":"demo.mp4","contentType":"video/mp4","sizeBytes":10,"status":"ACTIVE"}
                    """.formatted(UUID_VIDEO);
            String path = request.getRequestURI().getPath();
            if (path.equals(FILES) && request.getRequestMethod().equals("POST")) {
                String multipart = new String(request.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                if (!multipart.contains("SYSTEM-LIBRARY") || !multipart.contains("demo.mp4")
                        || !multipart.contains("0123456789")) {
                    send(request, 400, "text/plain", "Malformed upload");
                    return;
                }
                UPLOADED.set(true);
                send(request, 201, "application/json", metadata);
            } else if (path.equals(FILES)) {
                send(request, 200, "application/json",
                        "{\"page\":0,\"totalPages\":1,\"items\":[" + (UPLOADED.get() ? metadata : "") + "]}");
            } else if (UPLOADED.get() && path.equals(FILES + "/" + UUID_VIDEO + "/content")) {
                send(request, 200, "video/mp4", "0123456789");
            } else if (UPLOADED.get() && path.equals(FILES + "/" + UUID_VIDEO)) {
                send(request, 200, "application/json", metadata);
            } else {
                send(request, 404, "text/plain", "Missing file");
            }
        }
    }

    private static void send(HttpExchange exchange, int status, String mime, String body) throws IOException {
        byte[] content = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", mime);
        exchange.sendResponseHeaders(status, content.length);
        exchange.getResponseBody().write(content);
    }
}
