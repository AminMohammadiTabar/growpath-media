package com.growthpath.controller.admin;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.RestClientException;

import java.io.IOException;

/** Maps DMS failures without disclosing upstream response bodies or file paths. */
@ControllerAdvice(assignableTypes = {ConnectedMediaController.class, ConnectedVideosController.class})
@ConditionalOnProperty(name = "growthpath.admin-media.enabled", havingValue = "true")
@Slf4j
class AdminMediaErrors {
    @ExceptionHandler(IllegalArgumentException.class)
    void rejected(HttpServletResponse response) throws IOException {
        if (!response.isCommitted()) {
            response.sendError(HttpStatus.NOT_FOUND.value());
        }
    }

    @ExceptionHandler({IllegalStateException.class, RestClientException.class})
    void unavailable(HttpServletResponse response) throws IOException {
        log.warn("Admin media upstream operation failed committed={}", response.isCommitted());
        if (!response.isCommitted()) {
            response.reset();
            response.setHeader("Cache-Control", "no-store");
            response.sendError(HttpStatus.BAD_GATEWAY.value());
        }
    }
}
