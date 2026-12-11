package com.growthpath.controller.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Renders the intentionally small, browser-only website settings prototype. */
@Controller
@RequestMapping("/admin/settings")
public class AdminSettingsController {

    /** Supplies shared navigation flags; settings are not persisted by this prototype. */
    @GetMapping
    public String settings(Model model) {
        model.addAttribute("heading", "تنظیمات وب‌سایت");
        model.addAttribute("pageTitle", "تنظیمات وب‌سایت | مسیر رشد");
        model.addAttribute("adminName", "مدیر سایت");
        model.addAttribute("settingsActive", true);
        model.addAttribute("settingsPage", true);
        return "admin/settings/list";
    }
}
