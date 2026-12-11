package com.growthpath.web;

import com.growthpath.service.ContentService;
import com.growthpath.service.SiteSettingsService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the five public Growth Path pages through Spring MVC and Mustache.
 * Home and services share public site settings. Home also shows published highlights.
 */
@Controller
public class PageController {
    private final ContentService content;
    private final SiteSettingsService siteSettings;

    public PageController(ContentService content, SiteSettingsService siteSettings) {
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
    public String contact(Model model) {
        return page(model, "pages/contact", "تماس با ما | مسیر رشد",
                "ارسال پیام و ارتباط با مسیر رشد برای کودک، دانش‌آموز و خانواده.", "contact");
    }

    /** Supplies shared SEO metadata and exactly one active navigation flag. */
    private String page(Model model, String view, String title, String description, String activePage) {
        // The same fixed catalogue powers the three views that expose service information.
        if ("home".equals(activePage) || "services".equals(activePage) || "contact".equals(activePage)) {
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
