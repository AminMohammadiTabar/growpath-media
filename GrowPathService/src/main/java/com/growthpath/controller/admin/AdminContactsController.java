package com.growthpath.controller.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Renders the local contact inbox prototype, without reading or storing real contact data. */
@Controller
@RequestMapping("/admin/contacts")
public class AdminContactsController {
    /** Supplies the shared layout flags and inbox-specific resources. */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("heading", "مدیریت ارتباط با مراجعین");
        model.addAttribute("pageTitle", "ارتباط با مراجعین | مسیر رشد");
        model.addAttribute("adminName", "مدیر سایت");
        model.addAttribute("contactsActive", true);
        model.addAttribute("contactsPage", true);
        return "admin/contacts/list";
    }
}
