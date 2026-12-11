package com.growthpath.controller.admin;

import com.growthpath.config.AdminMediaAccessFilter;
import com.growthpath.service.AdminMediaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

/** Connects the approved library to DMS for authenticated administrators. */
@Controller
@RequestMapping("/admin/media")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "growthpath.admin-media.enabled", havingValue = "true")
public class ConnectedMediaController {
    private final AdminMediaService media;

    /** Displays the scoped library and upload controls. */
    @GetMapping
    public String list(@RequestAttribute(AdminMediaAccessFilter.CSRF) String csrf, Model model) {
        model.addAttribute("heading", "کتابخانه رسانه");
        model.addAttribute("pageTitle", "کتابخانه رسانه | مسیر رشد");
        model.addAttribute("adminName", "مدیر سایت");
        model.addAttribute("mediaActive", true);
        model.addAttribute("mediaPage", true);
        model.addAttribute("liveMedia", true);
        model.addAttribute("csrf", csrf);
        model.addAttribute("library", media.library(false));
        return "admin/media/list";
    }

    /** Returns success only after DMS has stored the selected file. */
    @PostMapping("/upload")
    @ResponseBody
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public void upload(@RequestParam MultipartFile file, @RequestAttribute(AdminMediaAccessFilter.ACTOR) UUID actor) {
        media.upload(file, actor);
    }

    /** Streams a scoped library file for preview or download. */
    @GetMapping("/{id}/content")
    public void content(@PathVariable UUID id, @RequestAttribute(AdminMediaAccessFilter.ACTOR) UUID actor,
                        HttpServletRequest request, HttpServletResponse response) {
        String range = request.getHeader(HttpHeaders.IF_RANGE) == null ? request.getHeader(HttpHeaders.RANGE) : null;
        media.stream(id, range, "HEAD".equals(request.getMethod()), response);
    }
}
