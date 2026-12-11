package com.growthpath.controller.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Renders the moderation prototype; persistence and authorization belong to the integration phase. */
@Controller
@RequestMapping("/admin/comments")
public class AdminCommentsController {
    /** The browser uses fictional comments only; no real user data is modified. */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("heading", "مدیریت دیدگاه‌ها");
        model.addAttribute("pageTitle", "مدیریت دیدگاه‌ها | مسیر رشد");
        model.addAttribute("adminName", "مدیر سایت");
        model.addAttribute("commentsActive", true);
        model.addAttribute("commentsPage", true);
        return "admin/comments/list";
    }
}
