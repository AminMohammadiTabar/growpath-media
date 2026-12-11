package com.growthpath.controller;

import com.growthpath.dto.request.ArticleSearchRequest;
import com.growthpath.dto.request.MediaSearchRequest;
import com.growthpath.dto.response.MediaListing;

import com.growthpath.dto.response.PublicSiteSettings;

import com.growthpath.dto.response.HomeHighlights;

import com.growthpath.dto.response.ArticleListing;

import com.growthpath.domain.type.ConsultationType;

import com.growthpath.service.ContactService;
import com.growthpath.service.MediaService;
import com.growthpath.service.ContentService;
import com.growthpath.service.SiteSettingsService;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.Mockito.mock;

import static org.mockito.Mockito.verifyNoInteractions;

import static org.mockito.Mockito.when;

/** Unit tests for public view selection and the shared navigation contract. */
class PageControllerTest {
    private final ContentService content = mock(ContentService.class);
    private final SiteSettingsService siteSettings = mock(SiteSettingsService.class);
    private final MediaService media = mock(MediaService.class);
    private final PageController controller = new PageController(content, siteSettings, mock(ContactService.class), media);
    private record Page(String view, String flag, Function<ExtendedModelMap, String> handler) {}

    @Test
    void allPublicPagesExposeMetadataAndExactlyOneActiveLink() {
        when(content.getPublishedArticles(new ArticleSearchRequest("", null, 1))).thenReturn(
                new ArticleListing(List.of(), List.of(), "", 1, 0, false, false));
        when(media.getPublishedVideos(new MediaSearchRequest(null, 1))).thenReturn(
                new MediaListing(List.of(), List.of(), 1, false, false));
        // Arrange: cover all five public handlers, not just the homepage.
        var pages = List.of(new Page("home", "isHome", controller::home),
                new Page("services", "isServices", controller::services),
                new Page("articles", "isArticles", model -> controller.articles("", null, 1, model)),
                new Page("media", "isMedia", model -> controller.media(null, 1, model)),
                new Page("contact", "isContact", model -> controller.contact("", model)));
        for (var page : pages) {
            var model = new ExtendedModelMap();
            // Act and assert: route, SEO metadata, and exactly one active navigation flag.
            assertEquals("pages/" + page.view(), page.handler().apply(model));
            // The approved Persian brand must be identical across every route.
            assertTrue(((String) model.get("pageTitle")).contains("مسیر رشد"));
            assertFalse(((String) model.get("pageTitle")).contains("همراه رشد"));
            assertFalse(((String) model.get("metaDescription")).isBlank());
            for (var candidate : pages) {
                assertEquals(candidate.flag().equals(page.flag()), model.get(candidate.flag()));
            }
        }
    }

    @Test
    void homeAddsPublishedHighlightsAndPublicSettings() {
        var highlights = new HomeHighlights("News", "Video");
        var settings = new PublicSiteSettings("02112345678", null, null, null, null, null);
        when(content.getHomeHighlights()).thenReturn(highlights);
        when(siteSettings.getPublicSettings()).thenReturn(settings);
        var model = new ExtendedModelMap();

        controller.home(model);

        assertEquals(highlights, model.get("homeHighlights"));
        assertEquals(settings, model.get("publicSite"));
    }

    @Test
    void servicesAddsPublicSettingsAndUsesTheFixedCatalogue() {
        var settings = new PublicSiteSettings("02112345678", "info@example.invalid",
                "Tehran", null, null, null);
        when(siteSettings.getPublicSettings()).thenReturn(settings);
        var model = new ExtendedModelMap();

        assertEquals("pages/services", controller.services(model));
        assertEquals(settings, model.get("publicSite"));
        assertEquals(ConsultationType.catalogue(), model.get("serviceTypes"));
        verifyNoInteractions(content);
    }

    /** Home, service cards and contact topics must share one fixed catalogue. */
    @Test
    void fixedServicesAreConsistentAcrossPublicPages() {
        var home = new ExtendedModelMap();
        var services = new ExtendedModelMap();
        var contact = new ExtendedModelMap();
        controller.home(home);
        controller.services(services);
        controller.contact("", contact);
        var catalogue = ConsultationType.catalogue();
        assertEquals(6, catalogue.size());
        assertEquals(6, catalogue.stream().map(item -> item.get("anchor")).distinct().count());
        assertEquals(6, catalogue.stream().map(item -> item.get("label")).distinct().count());
        assertEquals(catalogue, home.get("serviceTypes"));
        assertEquals(catalogue, services.get("serviceTypes"));
        var contactOptions = (List<?>) contact.get("serviceTypes");
        assertEquals(catalogue.stream().map(item -> item.get("label")).toList(),
                contactOptions.stream().map(item -> ((java.util.Map<?, ?>) item).get("label")).toList());
    }
}
