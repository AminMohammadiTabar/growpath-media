package com.growthpath.controller.admin;

import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

/** Local UI prototype only. Changes live in the current HTTP session, not a database. */
@Controller
@RequestMapping("/admin/articles")
public class AdminArticlesController {
    // Session-local state is deliberately isolated from the public content and other browsers.
    private static final String KEY = "growthPathArticleDemo";
    private static final Map<String, String> TYPES = Map.of("ARTICLE", "مقاله", "NEWS", "خبر");
    private static final Map<String, String> STATES = Map.of("DRAFT", "پیش‌نویس", "PUBLISHED", "منتشر شده", "ARCHIVED", "بایگانی شده");

    /** Renders the text-only list with session-local content and category choices. */
    @GetMapping
    public String list(HttpSession session, Model model) {
        Demo demo = demo(session);
        base(model, "مدیریت اخبار و مقالات");
        model.addAttribute("articleRows", demo.rows.stream().map(AdminArticlesController::rowView).toList());
        model.addAttribute("categories", options(demo.categories, ""));
        return "admin/articles/list";
    }

    /** Opens the shared editor with an empty draft. */
    @GetMapping("/create")
    public String create(HttpSession session, Model model) {
        return editor(demo(session), new Item(0, "", "ARTICLE", "", "", "", "", "", "", "DRAFT", "", 0, 0, 0), false, model);
    }

    /** Opens an existing item or returns HTTP 404 if the ID is unknown. */
    @GetMapping("/{id}/edit")
    public String edit(@PathVariable("id") long id, HttpSession session, Model model) {
        Demo demo = demo(session);
        return editor(demo, find(demo, id), true, model);
    }

    /** Displays the saved session-local version; does not publish to the public site. */
    @GetMapping("/{id}/preview")
    public String preview(@PathVariable("id") long id, HttpSession session, Model model) {
        Item item = find(demo(session), id);
        base(model, "پیش‌نمایش محتوا");
        model.addAttribute("item", rowView(item));
        return "admin/articles/preview";
    }

    /** Validates form input, preserves existing engagement counts, and redirects after a successful save. */
    @PostMapping("/save")
    public String save(@RequestParam(name="id", defaultValue="0") long id,
                       @RequestParam("title") String title, @RequestParam("type") String type,
                       @RequestParam("category") String category, @RequestParam("summary") String summary,
                       @RequestParam("body") String body, @RequestParam(name="coverName", defaultValue="") String coverName,
                       @RequestParam(name="seoTitle", defaultValue="") String seoTitle,
                       @RequestParam(name="seoDescription", defaultValue="") String seoDescription,
                       @RequestParam("status") String status, HttpSession session, Model model, RedirectAttributes redirect) {
        Demo demo = demo(session);
        Item old = id == 0 ? null : find(demo, id);
        Item item = new Item(id, title.strip(), type, category, summary.strip(), body, coverName, seoTitle, seoDescription, status,
                old == null ? "" : old.publishedDate, old == null ? 0 : old.views, old == null ? 0 : old.likes, old == null ? 0 : old.comments);
        // Validate on the server as browser constraints can be bypassed.
        if (item.title.isBlank() || item.title.length() > 200 || !TYPES.containsKey(type) || !demo.categories.contains(category)
                || summary.length() > 500 || body.isBlank() || body.length() > 50000 || coverName.length() > 255
                || seoTitle.length() > 120 || seoDescription.length() > 300 || !List.of("DRAFT", "PUBLISHED").contains(status)) {
            model.addAttribute("error", "لطفاً عنوان، دسته‌بندی، متن و محدودیت طول فیلدها را بررسی کنید.");
            return editor(demo, item, id != 0, model);
        }
        // Preserve the first publication date and use POST/Redirect/GET after mutation.
        String date = publicationDate(item, status);
        long savedId = old == null ? demo.nextId++ : id;
        Item saved = new Item(savedId, item.title, type, category, item.summary, body, coverName, seoTitle, seoDescription, status, date, item.views, item.likes, item.comments);
        if (old != null) demo.rows.remove(old);
        demo.rows.add(0, saved);
        redirect.addFlashAttribute("notice", "محتوا در پیش‌نمایش محلی ذخیره شد.");
        return "redirect:/admin/articles";
    }

    /** Applies a confirmed delete, archive, or allowlisted status change. */
    @PostMapping("/{id}/action")
    public String action(@PathVariable("id") long id, @RequestParam("action") String action,
                         @RequestParam(name="status", defaultValue="") String status, HttpSession session, RedirectAttributes redirect) {
        Demo demo = demo(session);
        Item item = find(demo, id);
        if (action.equals("delete")) {
            demo.rows.remove(item);
        } else if (action.equals("archive") || (action.equals("status") && STATES.containsKey(status))) {
            String next = action.equals("archive") ? "ARCHIVED" : status;
            int index = demo.rows.indexOf(item);
            demo.rows.set(index, new Item(id, item.title, item.type, item.category, item.summary, item.body, item.coverName,
                    item.seoTitle, item.seoDescription, next, publicationDate(item, next), item.views, item.likes, item.comments));
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        redirect.addFlashAttribute("notice", "عملیات در پیش‌نمایش محلی انجام شد.");
        return "redirect:/admin/articles";
    }

    /** Adds a unique, nonblank category for the current prototype session. */
    @PostMapping("/categories")
    public String category(@RequestParam("name") String name, HttpSession session, RedirectAttributes redirect) {
        Demo demo = demo(session);
        String clean = name.strip();
        if (clean.isBlank() || clean.length() > 60 || demo.categories.contains(clean)) {
            redirect.addFlashAttribute("notice", "نام دسته‌بندی نامعتبر یا تکراری است.");
        } else {
            demo.categories.add(clean);
            redirect.addFlashAttribute("notice", "دسته‌بندی نمونه اضافه شد.");
        }
        return "redirect:/admin/articles";
    }

    /** Sets the first publication date; later changes retain that historical date. */
    private static String publicationDate(Item item, String status) {
        return status.equals("PUBLISHED") && item.publishedDate.isBlank() ? LocalDate.now().toString() : item.publishedDate;
    }

    /** Builds the shared create/edit model, including selected dropdown options. */
    private static String editor(Demo demo, Item item, boolean editing, Model model) {
        base(model, editing ? "ویرایش محتوا" : "ایجاد محتوای جدید");
        model.addAttribute("item", rowView(item));
        model.addAttribute("types", List.of(option("ARTICLE", "مقاله", item.type), option("NEWS", "خبر", item.type)));
        model.addAttribute("categories", options(demo.categories, item.category));
        model.addAttribute("editing", editing);
        return "admin/articles/editor";
    }

    /** Supplies the shared admin layout and enables article-specific resources. */
    private static void base(Model model, String heading) {
        model.addAttribute("pageTitle", heading + " | مسیر رشد");
        model.addAttribute("heading", heading);
        model.addAttribute("adminName", "مدیر سایت");
        model.addAttribute("articlesActive", true);
        model.addAttribute("articlesPage", true);
    }

    /** Maps the immutable demo record to escaped Mustache fields and localized labels. */
    private static Map<String, Object> rowView(Item i) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", i.id); row.put("title", i.title); row.put("type", i.type); row.put("typeLabel", TYPES.getOrDefault(i.type, ""));
        row.put("category", i.category); row.put("summary", i.summary); row.put("body", i.body); row.put("coverName", i.coverName);
        row.put("seoTitle", i.seoTitle); row.put("seoDescription", i.seoDescription); row.put("status", i.status);
        row.put("statusLabel", STATES.getOrDefault(i.status, "")); row.put("date", i.publishedDate.isBlank() ? "—" : i.publishedDate);
        row.put("views", i.views); row.put("likes", i.likes); row.put("comments", i.comments);
        return row;
    }

    /** Builds a single select option with its selected state. */
    private static Map<String, Object> option(String value, String label, String selected) {
        return Map.of("value", value, "label", label, "selected", value.equals(selected));
    }

    /** Builds category options for the current session. */
    private static List<Map<String, Object>> options(List<String> values, String selected) {
        return values.stream().map(v -> option(v, v, selected)).toList();
    }

    /** Resolves a record or fails explicitly instead of showing an unrelated item. */
    private static Item find(Demo demo, long id) {
        return demo.rows.stream().filter(i -> i.id == id).findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** Lazily initializes a separate in-memory dataset for each HTTP session. */
    private static Demo demo(HttpSession session) {
        synchronized (session) {
            Object existing = session.getAttribute(KEY);
            if (existing instanceof Demo d) return d;
            Demo d = new Demo(); session.setAttribute(KEY, d); return d;
        }
    }

    /** Immutable demonstration content; not a JPA entity or production domain model. */
    private record Item(long id, String title, String type, String category, String summary, String body,
                        String coverName, String seoTitle, String seoDescription, String status, String publishedDate,
                        int views, int likes, int comments) {}

    /** Mutable prototype state scoped to one HTTP session; not durable storage. */
    private static final class Demo {
        final List<String> categories = new ArrayList<>(List.of("فرزندپروری", "آموزشی", "روان‌شناسی کودک", "سبک زندگی", "اخبار سایت"));
        final List<Item> rows = new ArrayList<>(List.of(
                seed(1,"چگونه اعتمادبه‌نفس را در کودکان تقویت کنیم؟","ARTICLE","فرزندپروری","PUBLISHED","2026-11-28",3850,124,18),
                seed(2,"برگزاری کارگاه مهارت‌های تحصیلی برای دانش‌آموزان","NEWS","آموزشی","PUBLISHED","2026-11-25",2410,89,7),
                seed(3,"مدیریت احساسات در نوجوانان","ARTICLE","روان‌شناسی کودک","PUBLISHED","2026-11-20",4980,156,21),
                seed(4,"نقش تغذیه سالم در رشد ذهنی کودکان","ARTICLE","سبک زندگی","DRAFT","",0,0,0),
                seed(5,"معرفی خدمات جدید مسیر رشد","NEWS","اخبار سایت","ARCHIVED","2026-11-15",310,12,0),
                seed(6,"راهکارهای افزایش تمرکز در مطالعه","ARTICLE","آموزشی","PUBLISHED","2026-11-12",760,32,5),
                seed(7,"گفت‌وگو با فرزندان درباره مدرسه","ARTICLE","فرزندپروری","DRAFT","",0,0,0),
                seed(8,"معرفی برنامه آموزشی والدین","NEWS","اخبار سایت","PUBLISHED","2026-11-08",280,9,1),
                seed(9,"عادت‌های کوچک برای یادگیری بهتر","ARTICLE","آموزشی","PUBLISHED","2026-11-05",502,26,3),
                seed(10,"زمان بازی و استراحت کودکان","ARTICLE","سبک زندگی","DRAFT","",0,0,0),
                seed(11,"نشست آشنایی با مشاوره تحصیلی","NEWS","اخبار سایت","PUBLISHED","2026-11-01",205,8,2),
                seed(12,"همدلی در خانواده","ARTICLE","فرزندپروری","PUBLISHED","2026-10-28",644,38,4)));
        long nextId = 13;
    }

    /** Constructs fictional sample content for the initial review dataset. */
    private static Item seed(long id, String title, String type, String category, String status, String date, int views, int likes, int comments) {
        return new Item(id, title, type, category, "خلاصه نمونه برای بررسی طراحی رابط کاربری.",
                "# " + title + "\n\nاین متن صرفاً برای بررسی طراحی ویرایشگر قرار داده شده است و محتوای منتشرشده واقعی نیست.",
                "", "", "", status, date, views, likes, comments);
    }
}
