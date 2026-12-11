package com.growthpath.controller;

import com.growthpath.dto.request.ArticleSearchRequest;
import com.growthpath.dto.request.ContactMessageRequest;
import com.growthpath.dto.request.MediaSearchRequest;
import com.growthpath.exception.InvalidContactSubmissionException;

import com.growthpath.domain.type.ConsultationType;

import com.growthpath.service.ContactService;
import com.growthpath.service.ContentService;
import com.growthpath.service.SiteSettingsService;
import com.growthpath.service.MediaService;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.HashMap;
import java.util.Map;

/**
 * Serves the five public Growth Path pages through Spring MVC and Mustache.
 * Home and services share public site settings. Home also shows published highlights.
 */
@Controller
@RequiredArgsConstructor
public class PageController {
    private final ContentService content;
    private final SiteSettingsService siteSettings;
    private final ContactService contactService;
    private final MediaService mediaService;

    /** Renders the public home page, including its legacy HTML alias. */
    @GetMapping({"/", "/index.html"})
    public String home(Model model) {
        model.addAttribute("homeHighlights", content.getHomeHighlights());
        model.addAttribute("publicSite", siteSettings.getPublicSettings());
        return page(model, "pages/home", "مسیر رشد | مشاوره کودکان و دانش‌آموزان",
                "مسیر رشد؛ مشاوره آموزشی و تربیتی کودکان، دانش‌آموزان و خانواده‌ها.", "home");
    }

    /** Renders the fixed catalogue with public contact settings on both services routes. */
    @GetMapping({"/services", "/services.html"})
    public String services(Model model) {
        model.addAttribute("publicSite", siteSettings.getPublicSettings());
        return page(model, "pages/services", "خدمات ما | مسیر رشد",
                "خدمات مشاوره تربیتی، آموزشی و تحصیلی مسیر رشد برای کودکان، دانش‌آموزان و خانواده‌ها.", "services");
    }

    /** Renders published articles and news with server-side search, category and page filters. */
    @GetMapping({"/articles", "/articles.html"})
    public String articles(@RequestParam(name = "q", defaultValue = "") String query,
                           @RequestParam(name = "category", required = false) Long categoryId,
                           @RequestParam(name = "page", defaultValue = "1") int pageNumber, Model model) {
        var listing = content.getPublishedArticles(new ArticleSearchRequest(query, categoryId, pageNumber));
        model.addAttribute("articles", listing.cards());
        model.addAttribute("query", listing.query());
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("allCategories", categoryId == null);
        model.addAttribute("allCategoriesUrl", articlesUrl(listing.query(), null, 1));
        model.addAttribute("clearSearchUrl", articlesUrl("", categoryId, 1));
        model.addAttribute("articleTotal", listing.total());
        model.addAttribute("articleCategories", listing.categories().stream().map(category -> Map.of(
                "label", category.name(), "active", category.id().equals(categoryId),
                "url", articlesUrl(listing.query(), category.id(), 1))).toList());
        if (listing.previous()) {
            model.addAttribute("previousArticlesUrl", articlesUrl(listing.query(), categoryId, listing.page() - 1));
        }
        if (listing.next()) {
            model.addAttribute("nextArticlesUrl", articlesUrl(listing.query(), categoryId, listing.page() + 1));
        }
        model.addAttribute("publicSite", siteSettings.getPublicSettings());
        return page(model, "pages/articles", "خبرها و مقالات | مسیر رشد",
                "مطالب آموزشی و تربیتی مسیر رشد درباره کودکان، دانش‌آموزان و خانواده‌ها.", "articles");
    }

    // Encode the search term as a URI variable so reserved characters cannot alter the query string.
    private static String articlesUrl(String query, Long categoryId, int page) {
        var url = UriComponentsBuilder.fromPath("/articles").fragment("articles-list");
        if (!query.isEmpty()) {
            url.queryParam("q", "{query}");
        }
        if (categoryId != null) {
            url.queryParam("category", categoryId);
        }
        if (page > 1) {
            url.queryParam("page", page);
        }
        return url.encode().buildAndExpand(Map.of("query", query)).toUriString();
    }

    /** Renders the published video gallery and category navigation on both public media routes. */
    @GetMapping({"/media", "/media.html"})
    public String media(@RequestParam(name = "category", required = false) Long categoryId,
                        @RequestParam(name = "page", defaultValue = "1") int pageNumber, Model model) {
        var listing = mediaService.getPublishedVideos(new MediaSearchRequest(categoryId, pageNumber));
        model.addAttribute("videos", listing.cards());
        model.addAttribute("allVideoCategories", categoryId == null);
        model.addAttribute("videoCategories", listing.categories().stream().map(category -> Map.of(
                "label", category.label(), "active", Long.valueOf(category.id()).equals(categoryId),
                "url", mediaUrl(category.id(), 1))).toList());
        if (listing.previous()) {
            model.addAttribute("previousMediaUrl", mediaUrl(categoryId, listing.page() - 1));
        }
        if (listing.next()) {
            model.addAttribute("nextMediaUrl", mediaUrl(categoryId, listing.page() + 1));
        }
        model.addAttribute("publicSite", siteSettings.getPublicSettings());
        return page(model, "pages/media", "بلاگ ویدئویی | مسیر رشد",
                "ویدئوهای آموزشی مسیر رشد درباره فرزندپروری، مهارت‌های یادگیری و رشد کودک.", "media");
    }

    private static String mediaUrl(Long categoryId, int pageNumber) {
        var url = UriComponentsBuilder.fromPath("/media").fragment("video-gallery");
        if (categoryId != null) {
            url.queryParam("category", categoryId);
        }
        if (pageNumber > 1) {
            url.queryParam("page", pageNumber);
        }
        return url.build().toUriString();
    }

    /** Renders the public contact page, including its legacy HTML alias. */
    @GetMapping({"/contact", "/contact.html"})
    public String contact(@RequestParam(name = "subject", defaultValue = "") String subject, Model model) {
        String view = page(model, "pages/contact", "تماس با ما | مسیر رشد",
                "ارسال پیام و ارتباط با مسیر رشد برای کودک، دانش‌آموز و خانواده.", "contact");
        model.addAttribute("publicSite", siteSettings.getPublicSettings());
        model.addAttribute("otherSubjectSelected", ContactService.OTHER_SUBJECT.equals(subject));
        model.addAttribute("serviceTypes", ConsultationType.catalogue().stream().map(item -> {
            Map<String, Object> option = new HashMap<>(item);
            option.put("selected", item.get("label").equals(subject));
            return option;
        }).toList());
        return view;
    }

    /** Persists a public message, then redirects to a confirmation without putting form data in the URL. */
    @PostMapping("/contact")
    public String submitContact(@RequestParam(defaultValue = "") String name,
                                @RequestParam(defaultValue = "") String phone,
                                @RequestParam(defaultValue = "") String subject,
                                @RequestParam(defaultValue = "") String email,
                                @RequestParam(defaultValue = "") String message,
                                Model model, RedirectAttributes redirect, HttpServletResponse response) {
        try {
            contactService.submit(new ContactMessageRequest(name, phone, subject, email, message));
        } catch (InvalidContactSubmissionException error) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setHeader("Cache-Control", "no-store");
            model.addAttribute("contactError", error.getMessage());
            model.addAttribute("contactName", bounded(name, ContactService.MAX_NAME_LENGTH));
            model.addAttribute("contactPhone", bounded(phone, ContactService.MAX_PHONE_INPUT_LENGTH));
            model.addAttribute("contactEmail", bounded(email, ContactService.MAX_EMAIL_LENGTH));
            model.addAttribute("contactMessage", bounded(message, ContactService.MAX_MESSAGE_LENGTH));
            return contact(subject, model);
        }
        redirect.addFlashAttribute("contactSent", true);
        return "redirect:/contact#contact-form";
    }

    // Re-render escaped, bounded values only on validation failure.
    private static String bounded(String value, int limit) {
        return value.length() <= limit ? value : value.substring(0, limit);
    }

    /** Supplies shared SEO metadata and exactly one active navigation flag. */
    private String page(Model model, String view, String title, String description, String activePage) {
        // The same fixed catalogue powers the three views that expose service information.
        if ("home".equals(activePage) || "services".equals(activePage)) {
            model.addAttribute("serviceTypes", ConsultationType.catalogue());
        }
        model.addAttribute("pageTitle", title);
        model.addAttribute("metaDescription", description);
        model.addAttribute("isHome", "home".equals(activePage));
        model.addAttribute("isServices", "services".equals(activePage));
        model.addAttribute("isArticles", "articles".equals(activePage));
        model.addAttribute("isMedia", "media".equals(activePage));
        model.addAttribute("isContact", "contact".equals(activePage));
        return view;
    }
}
