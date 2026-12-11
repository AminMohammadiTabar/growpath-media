package com.growthpath.controller;

import com.growthpath.domain.type.ConsultationType;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.util.HtmlUtils;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Integration tests against the actual embedded server, MVC mappings and Mustache renderer. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GrowthPathHttpTest {
    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    /** Each client owns a cookie jar to model a separate browser session. */
    private HttpClient client() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    private URI uri(String path) { return URI.create("http://127.0.0.1:" + port + path); }

    private HttpResponse<String> get(HttpClient client, String path) throws Exception {
        return client.send(HttpRequest.newBuilder(uri(path)).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    /** Encode form fields exactly as a browser sends an ordinary HTML form. */
    private HttpResponse<String> post(HttpClient client, String path, Map<String, String> fields) throws Exception {
        String body = fields.entrySet().stream().map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)
                + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8)).collect(Collectors.joining("&"));
        return client.send(HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    @Test
    void homeRendersPublishedHighlightsAndPublicFooterOnBothRoutes() throws Exception {
        String key = java.util.UUID.randomUUID().toString();
        Long categoryId = jdbc.queryForObject("INSERT INTO categories(name) VALUES (?) RETURNING id",
                Long.class, key);
        String previousEmail = jdbc.queryForObject("SELECT contact_email FROM site_settings WHERE id = 1", String.class);
        try {
            jdbc.update("UPDATE site_settings SET contact_email = ? WHERE id = 1", "home@example.invalid");
            jdbc.update("""
                    INSERT INTO contents(category_id, content_type, status, title, slug, published_at)
                    VALUES (?, 'NEWS', 'PUBLISHED', ?, ?, CURRENT_TIMESTAMP)
                    """, categoryId, "Home <published> " + key, key + "-published");
            jdbc.update("""
                    INSERT INTO contents(category_id, content_type, status, title, slug)
                    VALUES (?, 'ARTICLE', 'DRAFT', ?, ?)
                    """, categoryId, "Hidden draft " + key, key + "-draft");

            for (String path : List.of("/", "/index.html")) {
                var response = get(client(), path);
                assertEquals(200, response.statusCode());
                assertTrue(response.body().contains("Home &lt;published&gt; " + key));
                assertFalse(response.body().contains("Hidden draft " + key));
                assertTrue(response.body().contains("home@example.invalid"));
            }
        } finally {
            jdbc.update("UPDATE site_settings SET contact_email = ? WHERE id = 1", previousEmail);
            jdbc.update("DELETE FROM contents WHERE category_id = ?", categoryId);
            jdbc.update("DELETE FROM categories WHERE id = ?", categoryId);
        }
    }

    @Test
    void servicesRendersCatalogueAndPublicFooterOnBothRoutes() throws Exception {
        var previous = jdbc.queryForMap("""
                SELECT contact_email, whatsapp_url, telegram_url FROM site_settings WHERE id = 1
                """);
        try {
            jdbc.update("""
                    UPDATE site_settings SET contact_email = ?, whatsapp_url = ?, telegram_url = ? WHERE id = 1
                    """, "services@example.invalid", "https://wa.me/123", "https://t.me.example.invalid");

            for (String path : List.of("/services", "/services.html")) {
                var response = get(client(), path);
                assertEquals(200, response.statusCode());
                String body = response.body();
                String decoded = HtmlUtils.htmlUnescape(body);
                for (var service : ConsultationType.catalogue()) {
                    assertTrue(body.contains("id=\"" + service.get("anchor") + "\""));
                    assertTrue(decoded.contains("href=\"" + service.get("contactUrl") + "\""),
                            () -> "Missing contact link for " + service.get("anchor"));
                }
                assertTrue(body.contains("services@example.invalid"));
                assertTrue(body.contains("href=\"https://wa.me/123\""));
                assertTrue(body.contains("class=\"social-telegram\" href=\"#\" aria-disabled=\"true\""));
                assertFalse(body.contains("https://t.me.example.invalid"));
            }
        } finally {
            jdbc.update("""
                    UPDATE site_settings SET contact_email = ?, whatsapp_url = ?, telegram_url = ? WHERE id = 1
                    """, previous.get("contact_email"), previous.get("whatsapp_url"), previous.get("telegram_url"));
        }
    }

    @Test
    void articlesSearchAndPagesExposeOnlyPublishedNewsAndArticles() throws Exception {
        // A dedicated category makes the assertions independent of any content already in the test database.
        String key = java.util.UUID.randomUUID().toString();
        Long category = jdbc.queryForObject("INSERT INTO categories(name) VALUES (?) RETURNING id", Long.class, key);
        try {
            for (int index = 0; index < 7; index++) {
                jdbc.update("""
                        INSERT INTO contents(category_id, content_type, status, title, slug, summary, body, published_at)
                        VALUES (?, ?, 'PUBLISHED', ?, ?, ?, ?, CURRENT_TIMESTAMP)
                        """, category, index == 6 ? "NEWS" : "ARTICLE", "Published " + index,
                        key + "-published-" + index, key, index == 0 ? null : "<visible>");
            }
            for (String status : List.of("DRAFT", "ARCHIVED")) {
                jdbc.update("""
                        INSERT INTO contents(category_id, content_type, status, title, slug, summary)
                        VALUES (?, 'ARTICLE', ?, ?, ?, ?)
                        """, category, status, "Hidden " + status, key + status, key);
            }
            jdbc.update("""
                    INSERT INTO contents(category_id, content_type, status, title, slug, summary, video_document_id, published_at)
                    VALUES (?, 'VIDEO', 'PUBLISHED', 'Hidden video', ?, ?, ?, CURRENT_TIMESTAMP)
                    """, category, key + "-video", key, java.util.UUID.randomUUID());
            String filters = "?q=" + key + "&category=" + category;
            var first = get(client(), "/articles.html" + filters);
            assertEquals(200, first.statusCode());
            assertTrue(first.body().contains("Published 6"));
            assertFalse(first.body().contains("Published 0"));
            assertTrue(first.body().contains("rel=\"next\""));
            assertTrue(first.body().contains("&lt;visible&gt;"));
            assertFalse(first.body().contains("Hidden "));
            var second = get(client(), "/articles" + filters + "&page=2");
            assertTrue(second.body().contains("Published 0"));
            assertTrue(second.body().contains("متن کامل در دسترس نیست."));
            assertTrue(second.body().contains("rel=\"prev\""));
            assertFalse(second.body().contains("rel=\"next\""));
            assertTrue(get(client(), "/articles?q=unmatched-" + key).body().contains("id=\"article-empty\""));
        } finally {
            jdbc.update("DELETE FROM contents WHERE category_id = ?", category);
            jdbc.update("DELETE FROM categories WHERE id = ?", category);
        }
    }

    @Test
    void publicRoutesAndLegacyAliasesRenderSharedNavigation() throws Exception {
        var client = client();
        for (String path : List.of("/", "/services", "/articles", "/media", "/contact", "/index.html",
                "/services.html", "/articles.html", "/media.html", "/contact.html")) {
            var response = get(client, path);
            assertEquals(200, response.statusCode(), path);
            assertTrue(response.body().contains("dir=\"rtl\""), path);
            // Verify shared branding and tooltip assets on actual server-rendered pages.
            assertTrue(response.body().contains("مسیر رشد"), path);
            assertTrue(response.body().contains("/js/tooltips.js"), path);
            assertTrue(response.body().contains("/css/tooltips.css"), path);
            for (String link : List.of("/services", "/articles", "/media", "/contact")) {
                assertTrue(response.body().contains("href=\"" + link + "\""), path + " -> " + link);
            }
        }
    }

    @Test
    void adminRoutesAndResourcesAreReachable() throws Exception {
        var client = client();
        var entry = get(client, "/admin");
        assertEquals(302, entry.statusCode());
        assertTrue(entry.headers().firstValue("location").orElseThrow().endsWith("/admin/dashboard"));
        for (String path : List.of("/admin/dashboard", "/admin/articles", "/admin/articles/create",
                "/admin/articles/1/edit", "/admin/articles/1/preview")) {
            var response = get(client, path);
            assertEquals(200, response.statusCode(), path);
            assertTrue(response.body().contains("href=\"/admin/articles\""), path);
            assertTrue(response.body().contains("href=\"/admin/dashboard\""), path);
        }
        for (String path : List.of("/css/styles.css", "/css/admin.css", "/css/admin-articles.css", "/js/script.js",
                "/js/admin.js", "/js/admin-articles.js", "/js/tooltips.js", "/css/tooltips.css", "/fonts/Vazirmatn-Variable.woff2", "/images/hero-kids.webp")) {
            assertEquals(200, get(client, path).statusCode(), path);
        }
        assertEquals(404, get(client, "/admin/articles/99999/edit").statusCode());
    }

    @Test
    void saveAndDeleteUsePostRedirectGetAndRemainSessionLocal() throws Exception {
        var client = client();
        get(client, "/admin/articles");
        // Submit a unique title, then verify the saved content is rendered only in this session.
        var form = Map.of("id", "0", "title", "Integration fixture unique", "type", "ARTICLE", "category", "فرزندپروری",
                "summary", "خلاصه", "body", "<script>alert(1)</script>", "status", "DRAFT");
        assertEquals(302, post(client, "/admin/articles/save", form).statusCode());
        assertTrue(get(client, "/admin/articles").body().contains("Integration fixture unique"));
        assertFalse(get(client(), "/admin/articles").body().contains("Integration fixture unique"));
        var preview = get(client, "/admin/articles/13/preview");
        assertEquals(200, preview.statusCode());
        assertTrue(preview.body().contains("&lt;script&gt;"));
        assertFalse(preview.body().contains("<script>alert(1)</script>"));
        assertEquals(302, post(client, "/admin/articles/13/action", Map.of("action", "delete")).statusCode());
        assertEquals(404, get(client, "/admin/articles/13/preview").statusCode());
    }

    @Test
    void invalidFormIsRenderedWithValidationMessage() throws Exception {
        var client = client();
        var response = post(client, "/admin/articles/save", Map.of("id", "0", "title", " ", "type", "ARTICLE",
                "category", "فرزندپروری", "summary", "", "body", "متن", "status", "DRAFT"));
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("class=\"article-error\""));
        assertEquals(400, post(client, "/admin/articles/1/action", Map.of("action", "invalid")).statusCode());
    }
    /** Verify real MVC mappings, shared navigation, static sample video and session-only mutations. */
    @Test
    void videoRoutesAndSessionLifecycle() throws Exception {
        var client = client();
        for (String path : List.of("/admin/videos", "/admin/videos/create", "/admin/videos/1/edit", "/admin/videos/1/preview")) {
            var response = get(client, path);
            assertEquals(200, response.statusCode(), path);
            assertTrue(response.body().contains("href=\"/admin/videos\""), path);
        }
        assertEquals(200, get(client, "/css/admin-videos.css").statusCode());
        assertEquals(200, get(client, "/js/admin-videos.js").statusCode());
        assertEquals(200, get(client, "/videos/demo/kids.mp4").statusCode());
        var fields = Map.of("id","0","title","Video integration unique","category","فرزندپروری",
                "summary","خلاصه","body","<script>alert(1)</script>","videoKey","study-video","coverKey","study-cover","status","PUBLISHED");
        assertEquals(302, post(client, "/admin/videos/save", fields).statusCode());
        var preview = get(client,"/admin/videos/9/preview");
        assertEquals(200, preview.statusCode());
        assertTrue(preview.body().contains("/videos/demo/study.mp4"));
        assertTrue(preview.body().contains("&lt;script&gt;"));
        assertFalse(get(client(),"/admin/videos").body().contains("Video integration unique"));
        assertFalse(get(client,"/media").body().contains("Video integration unique"));
        assertEquals(302, post(client,"/admin/videos/9/action",Map.of("action","delete")).statusCode());
        assertEquals(404, get(client,"/admin/videos/9/preview").statusCode());
    }

    /** Reject forged media keys, invalid actions and unknown IDs without mutating content. */
    @Test
    void invalidVideoInputAndUnknownRoutes() throws Exception {
        var client=client();
        var response=post(client,"/admin/videos/save",Map.of("title","عنوان","category","فرزندپروری",
                "summary","","body","","videoKey","kids-cover","status","PUBLISHED"));
        assertEquals(200,response.statusCode());
        assertTrue(response.body().contains("class=\"article-error\""));
        assertEquals(400,post(client,"/admin/videos/1/action",Map.of("action","invalid")).statusCode());
        assertEquals(404,get(client,"/admin/videos/99999/edit").statusCode());
    }
    /** Verify the actual MVC route and shared links; the preview has no upload endpoint. */
    @Test
    void mediaLibraryRendersAndDoesNotAcceptUploadsYet() throws Exception {
        var client = client();
        var response = get(client, "/admin/media");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("id=\"upload-dialog\""));
        assertTrue(response.body().contains("kids-demo.mp4"));
        assertTrue(get(client, "/admin/dashboard").body().contains("href=\"/admin/media\""));
        assertEquals(200, get(client, "/js/admin-media.js").statusCode());
        assertEquals(200, get(client, "/videos/demo/kids.mp4").statusCode());
        assertTrue(post(client, "/admin/media/upload", Map.of()).statusCode() >= 400);
    }
    /** Check phase-one navigation on real MVC views; booking is not implemented. */
    @Test
    void revisedScopeUsesContactMessagesNotConsultationRequests() throws Exception {
        var client = client();
        for (String path : List.of("/admin/dashboard", "/admin/articles", "/admin/videos", "/admin/media")) {
            var response = get(client, path);
            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains("href=\"/admin/contacts\""));
            assertFalse(response.body().contains("data-planned=\"مدیریت خدمات\""));
            assertFalse(response.body().contains("data-planned=\"درخواست‌های مشاوره\""));
        }
        assertEquals(404, get(client, "/admin/services").statusCode());
        assertEquals(404, get(client, "/admin/consultations").statusCode());
        var contact = get(client, "/contact");
        assertEquals(200, contact.statusCode());
        assertTrue(contact.body().contains("id=\"contact-message-form\""));
        assertFalse(contact.body().contains("name=\"child-age\""));
        for (var item : ConsultationType.catalogue()) {
            assertTrue(contact.body().contains(item.get("label")));
        }
    }
    /** Verify moderation route and shared navigation on the real server. */
    @Test
    void commentsRouteRenders() throws Exception {
        var client = client();
        assertEquals(200, get(client, "/admin/comments").statusCode());
        assertTrue(get(client, "/admin/dashboard").body().contains("href=\"/admin/comments\""));
        assertEquals(200, get(client, "/js/admin-comments.js").statusCode());
    }
    @Test
    void validContactMessagePersistsAndRefreshKeepsOneRow() throws Exception {
        var client = client();
        String email = java.util.UUID.randomUUID() + "@example.invalid";
        String subject = ConsultationType.PARENTING.label();
        try {
            assertTrue(get(client, "/contact.html?subject=" + URLEncoder.encode(subject, StandardCharsets.UTF_8))
                    .body().contains("<option selected>" + subject + "</option>"));
            var result = post(client, "/contact", Map.of("name", "نام آزمایشی", "phone", "۰۹۱۲۱۲۳۴۵۶۷",
                    "subject", subject, "email", email, "message", "متن آزمایشی"));
            assertEquals(302, result.statusCode());
            assertEquals("/contact#contact-form", result.headers().firstValue("Location").orElseThrow());
            assertTrue(get(client, "/contact").body().contains("پیام شما ثبت شد."));
            assertFalse(get(client, "/contact").body().contains("پیام شما ثبت شد."));
            var row = jdbc.queryForMap("SELECT subject_code, status, phone_number FROM contact_messages WHERE email = ?", email);
            assertEquals("PARENTING", row.get("subject_code"));
            assertEquals("NEW", row.get("status"));
            assertEquals("09121234567", row.get("phone_number"));
        } finally {
            jdbc.update("DELETE FROM contact_messages WHERE email = ?", email);
        }
    }

    @Test
    void invalidContactMessageReturnsFormWithEscapedValuesAndNoNewRow() throws Exception {
        String email = java.util.UUID.randomUUID() + "@example.invalid";
        var result = post(client(), "/contact", Map.of("name", "نام", "phone", "09121234567",
                "subject", "UNKNOWN", "email", email, "message", "<test>"));
        assertEquals(400, result.statusCode());
        assertEquals("no-store", result.headers().firstValue("Cache-Control").orElseThrow());
        assertTrue(result.body().contains("موضوع پیام را از فهرست انتخاب کنید."));
        assertTrue(result.body().contains("&lt;test&gt;"));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM contact_messages WHERE email = ?",
                Integer.class, email));
    }

    /** Inbox management still exposes its prototype view and assets. */
    @Test
    void contactInboxRouteAndNavigation() throws Exception {
        var client = client();
        var response = get(client, "/admin/contacts");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("id=\"contact-review-form\""));
        assertTrue(response.body().contains("href=\"/admin/contacts\""));
        assertTrue(get(client, "/admin/dashboard").body().contains("href=\"/admin/contacts\""));
        assertEquals(200, get(client, "/js/admin-contacts.js").statusCode());
        assertEquals(200, get(client, "/css/admin-contacts.css").statusCode());
        assertTrue(post(client, "/contact", Map.of()).statusCode() >= 400);
        assertTrue(post(client, "/admin/contacts/1/save", Map.of()).statusCode() >= 400);
    }
    /** Account UI is reachable; no real user creation or mutation endpoint exists yet. */
    @Test
    void usersRouteAndNavigationAreAvailableWithoutRealMutation() throws Exception {
        var client = client();
        var response = get(client, "/admin/users");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("id=\"user-form\""));
        assertTrue(response.body().contains("value=\"PANEL_USER\""));
        assertTrue(get(client, "/admin/dashboard").body().contains("href=\"/admin/users\""));
        assertEquals(200, get(client, "/js/admin-users.js").statusCode());
        assertTrue(post(client, "/admin/users", Map.of()).statusCode() >= 400);
    }
    /** Verify the simplified settings route and ensure the prototype has no persistence/upload endpoint. */
    @Test
    void websiteSettingsRenderWithOnlyTheApprovedGroups() throws Exception {
        var client = client();
        var response = get(client, "/admin/settings");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("id=\"settings-tab-general\""));
        assertTrue(response.body().contains("id=\"settings-tab-contact\""));
        assertTrue(response.body().contains("id=\"settings-tab-social\""));
        assertTrue(response.body().contains("id=\"settings-tab-email\""));
        assertTrue(response.body().contains("href=\"/admin/settings\""));
        assertTrue(get(client, "/admin/dashboard").body().contains("href=\"/admin/settings\""));
        assertEquals(200, get(client, "/css/admin-settings.css").statusCode());
        assertEquals(200, get(client, "/js/admin-settings.js").statusCode());
        assertFalse(response.body().contains("name=\"siteName\""));
        assertFalse(response.body().contains("name=\"siteUrl\""));
        assertFalse(response.body().contains("تنظیمات سئو"));
        assertTrue(post(client, "/admin/settings/save", Map.of()).statusCode() >= 400);
        assertTrue(post(client, "/admin/settings/upload", Map.of()).statusCode() >= 400);
    }

}
