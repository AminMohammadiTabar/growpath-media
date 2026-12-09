package com.growthpath.web;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import java.util.List;
import java.util.function.Function;
import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for public view selection and the shared navigation contract. */
class PageControllerTest {
    private final PageController controller = new PageController();
    private record Page(String view, String flag, Function<ExtendedModelMap, String> handler) {}

    @Test
    void allPublicPagesExposeMetadataAndExactlyOneActiveLink() {
        // Arrange: cover all five public handlers, not just the homepage.
        var pages = List.of(new Page("home", "isHome", controller::home),
                new Page("services", "isServices", controller::services),
                new Page("articles", "isArticles", controller::articles),
                new Page("media", "isMedia", controller::media),
                new Page("contact", "isContact", controller::contact));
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

    /** Home, service cards and contact topics must share one fixed catalogue. */
    @Test
    void fixedServicesAreConsistentAcrossPublicPages() {
        var home = new ExtendedModelMap();
        var services = new ExtendedModelMap();
        var contact = new ExtendedModelMap();
        controller.home(home);
        controller.services(services);
        controller.contact(contact);
        var catalogue = ConsultationType.catalogue();
        assertEquals(6, catalogue.size());
        assertEquals(6, catalogue.stream().map(item -> item.get("anchor")).distinct().count());
        assertEquals(6, catalogue.stream().map(item -> item.get("label")).distinct().count());
        assertEquals(catalogue, home.get("serviceTypes"));
        assertEquals(catalogue, services.get("serviceTypes"));
        assertEquals(catalogue, contact.get("serviceTypes"));
    }
}
