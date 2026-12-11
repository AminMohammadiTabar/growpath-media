package com.growthpath.controller.admin;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Renders the approved media library UI using bundled, read-only demonstration assets. */
@Controller
@ConditionalOnProperty(name = "growthpath.admin-media.enabled", havingValue = "false", matchIfMissing = true)
@RequestMapping("/admin/media")
public class AdminMediaController {
    /** No upload endpoint exists until the real DMS API contract has been reviewed. */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("heading", "کتابخانه رسانه");
        model.addAttribute("pageTitle", "کتابخانه رسانه | مسیر رشد");
        model.addAttribute("adminName", "مدیر سایت");
        model.addAttribute("mediaActive", true);
        model.addAttribute("mediaPage", true);
        model.addAttribute("library", DemoMediaCatalog.view());
        return "admin/media/list";
    }
}
