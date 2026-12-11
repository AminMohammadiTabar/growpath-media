package com.growthpath.controller;

import com.growthpath.service.MediaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Same-origin asset endpoints indexed by public content ID. */
@RestController
@RequestMapping("/media/{id}")
@RequiredArgsConstructor
public class PublicMediaController {
    private final MediaService media;

    /** Delivers the published video, optionally from a requested byte offset. */
    @GetMapping("/video")
    public void video(@PathVariable long id, @RequestHeader(name = HttpHeaders.RANGE, required = false) String range,
                      HttpServletRequest request, HttpServletResponse response) {
        // Without a public validator, an If-Range request must receive the full representation.
        media.streamVideo(id, request.getHeader(HttpHeaders.IF_RANGE) == null ? range : null,
                "HEAD".equals(request.getMethod()), response);
    }

    /** Delivers the optional cover of a published video. */
    @GetMapping("/cover")
    public void cover(@PathVariable long id, HttpServletRequest request, HttpServletResponse response) {
        media.streamCover(id, "HEAD".equals(request.getMethod()), response);
    }
}
