package com.growthpath.web;

import com.growthpath.service.ContactService;
import com.growthpath.service.ContentService;
import com.growthpath.service.SiteSettingsService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

/**
 * Serves the five public Growth Path pages through Spring MVC and Mustache.
 * Home and services share public site settings. Home also shows published highlights.
 */
@Controller
public class PageController {
    private final ContentService content;
    private final ContactService contactService;
    private final SiteSettingsService siteSettings;

    public PageController(ContentService content, SiteSettingsService siteSettings, ContactService contactService) {
        this.contactService = contactService;
        this.content = content;
        this.siteSettings = siteSettings;
    }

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

    /** Renders the public articles page, including its legacy HTML alias. */
    @GetMapping({"/articles", "/articles.html"})
    public String articles(Model model) {
        return page(model, "pages/articles", "خبرها و مقالات | مسیر رشد",
                "مطالب آموزشی و تربیتی مسیر رشد درباره کودکان، دانش‌آموزان و خانواده‌ها.", "articles");
    }

    /** Renders the public media page, including its legacy HTML alias. */
    @GetMapping({"/media", "/media.html"})
    public String media(Model model) {
        return page(model, "pages/media", "بلاگ ویدئویی | مسیر رشد",
                "ویدئوهای آموزشی مسیر رشد درباره فرزندپروری، مهارت‌های یادگیری و رشد کودک.", "media");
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
            contactService.submit(name, phone, subject, email, message);
        } catch (ContactService.InvalidSubmission error) {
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
