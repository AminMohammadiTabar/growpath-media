package com.growthpath.config;

import com.growthpath.client.auth.AdminAuthClient;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

/** Protects both real media admin routes before MVC binds form fields or reads uploads. */
@Component
@Slf4j
@RequiredArgsConstructor
@ConditionalOnProperty(name = "growthpath.admin-media.enabled", havingValue = "true")
public class AdminMediaAccessFilter extends OncePerRequestFilter {
    public static final String ACTOR = "growthPathAdmin";
    public static final String CSRF = "growthPathMediaCsrf";
    public static final String CSRF_HEADER = "X-GrowthPath-CSRF";

    private final AdminAuthClient auth;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return !path.equals("/admin/media") && !path.startsWith("/admin/media/")
                && !path.equals("/admin/videos") && !path.startsWith("/admin/videos/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        response.setHeader("Cache-Control", "no-store");
        UUID actor;
        try {
            actor = auth.requireAdmin(authCookie(request));
        } catch (ResponseStatusException denied) {
            log.debug("Media administration rejected status={}", denied.getStatusCode().value());
            response.sendError(denied.getStatusCode().value());
            return;
        }
        request.setAttribute(ACTOR, actor);
        var session = request.getSession();
        boolean read = "GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod());
        String token;
        synchronized (session) {
            token = (String) session.getAttribute(CSRF);
            if (token == null && read) {
                token = UUID.randomUUID().toString();
                session.setAttribute(CSRF, token);
            }
        }
        if (!read) {
            String supplied = request.getHeader(CSRF_HEADER);
            // Only URL-encoded forms use the field. Multipart requests must send their token in a header.
            if (supplied == null && request.getContentType() != null
                    && request.getContentType().startsWith("application/x-www-form-urlencoded")) {
                supplied = request.getParameter("_csrf");
            }
            if (token == null || supplied == null || !MessageDigest.isEqual(
                    token.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8))) {
                response.sendError(403);
                return;
            }
        }
        request.setAttribute(CSRF, token);
        chain.doFilter(request, response);
    }

    private static String authCookie(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if ("JSESSIONID".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }
}
