package com.growthpath.controller.admin;

import com.growthpath.config.AdminMediaAccessFilter;
import com.growthpath.domain.entity.Content.ContentStatus;
import com.growthpath.dto.request.VideoEditRequest;
import com.growthpath.service.AdminMediaService;
import com.growthpath.service.AdminVideoService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

/** Uses the approved video administration pages with persisted video posts. */
@Controller
@RequestMapping("/admin/videos")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "growthpath.admin-media.enabled", havingValue = "true")
public class ConnectedVideosController {
    private static final String LIST = "redirect:/admin/videos";
    private final AdminVideoService videos;
    private final AdminMediaService media;

    /** Provides the protected common layout and token for all video handlers. */
    @ModelAttribute
    public void layout(@RequestAttribute(AdminMediaAccessFilter.CSRF) String csrf, Model model) {
        model.addAttribute("liveMedia", true);
        model.addAttribute("csrf", csrf);
        model.addAttribute("adminName", "مدیر سایت");
        model.addAttribute("videosActive", true);
        model.addAttribute("videosPage", true);
    }

    /** Displays persisted videos and category filters. */
    @GetMapping
    public String list(Model model) {
        heading(model, "مدیریت بلاگ چندرسانه‌ای");
        model.addAttribute("videoRows", videos.list());
        model.addAttribute("categories", videos.categoryOptions(null, false));
        return "admin/videos/list";
    }

    /** Opens a blank video editor with the scoped DMS picker. */
    @GetMapping("/create")
    public String create(Model model) {
        return editor(0, model);
    }

    /** Edits a saved video. */
    @GetMapping("/{id}/edit")
    public String edit(@PathVariable long id, Model model) {
        if (id <= 0) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        }
        return editor(id, model);
    }

    /** Previews the saved video and cover through the protected library routes. */
    @GetMapping("/{id}/preview")
    public String preview(@PathVariable long id, Model model) {
        if (id <= 0) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        }
        heading(model, "پیش‌نمایش ویدئو");
        model.addAttribute("item", videos.editor(id));
        return "admin/videos/preview";
    }

    /** Saves a draft or publishes it after validating the DMS references. */
    @PostMapping("/save")
    public String save(@ModelAttribute VideoEditRequest video, @RequestAttribute(AdminMediaAccessFilter.ACTOR) UUID actor,
                       RedirectAttributes redirect) {
        try {
            videos.save(video, actor);
            redirect.addFlashAttribute("notice", "ویدئو ذخیره شد.");
            return LIST;
        } catch (IllegalArgumentException rejected) {
            redirect.addFlashAttribute("error", "عنوان، دسته‌بندی و فایل‌های انتخاب‌شده را بررسی کنید.");
            return video.id() == 0 ? "redirect:/admin/videos/create" : "redirect:/admin/videos/" + video.id() + "/edit";
        }
    }

    /** Applies the confirmed action to a saved video. */
    @PostMapping("/{id}/action")
    public String action(@PathVariable long id, @RequestParam String action,
                         @RequestParam(required = false) ContentStatus status,
                         @RequestAttribute(AdminMediaAccessFilter.ACTOR) UUID actor, RedirectAttributes redirect) {
        try {
            videos.change(id, action, status, actor);
            redirect.addFlashAttribute("notice", "عملیات ویدئو انجام شد.");
        } catch (IllegalArgumentException rejected) {
            redirect.addFlashAttribute("notice", "عملیات انجام نشد. وضعیت و فایل ویدئو را بررسی کنید.");
        }
        return LIST;
    }

    /** Creates a persisted category and returns to the video list. */
    @PostMapping("/categories")
    public String category(@RequestParam String name, @RequestAttribute(AdminMediaAccessFilter.ACTOR) UUID actor,
                           RedirectAttributes redirect) {
        try {
            videos.addCategory(name, actor);
            redirect.addFlashAttribute("notice", "دسته‌بندی ثبت شد.");
        } catch (IllegalArgumentException rejected) {
            redirect.addFlashAttribute("notice", "نام دسته‌بندی نامعتبر یا تکراری است.");
        }
        return LIST;
    }

    private String editor(long id, Model model) {
        var item = videos.editor(id);
        heading(model, id == 0 ? "ایجاد ویدئوی جدید" : "ویرایش ویدئو");
        model.addAttribute("item", item);
        model.addAttribute("editing", id != 0);
        model.addAttribute("categories", videos.categoryOptions(item.get("categoryId"), true));
        model.addAttribute("library", media.library(true));
        return "admin/videos/editor";
    }

    private static void heading(Model model, String heading) {
        model.addAttribute("pageTitle", heading + " | مسیر رشد");
        model.addAttribute("heading", heading);
    }
}
