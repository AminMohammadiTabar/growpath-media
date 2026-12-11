package com.growthpath.controller.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Renders the loopback-only account management prototype; Auth owns real accounts. */
@Controller
@RequestMapping("/admin/users")
public class AdminUsersController {
    /** Supplies the shared layout and page-specific assets without querying real accounts. */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("heading", "مدیریت کاربران");
        model.addAttribute("pageTitle", "مدیریت کاربران | مسیر رشد");
        model.addAttribute("adminName", "مدیر سایت");
        model.addAttribute("usersActive", true);
        model.addAttribute("usersPage", true);
        return "admin/users/list";
    }
}
