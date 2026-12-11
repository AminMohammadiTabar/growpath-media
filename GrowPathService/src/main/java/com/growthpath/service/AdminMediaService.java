package com.growthpath.service;

import com.growthpath.client.dms.DmsFileClient;
import com.growthpath.dto.response.DmsFileMetadataResponse;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Delivers the scoped DMS library shared by the media page and video editor. */
@Service
@Slf4j
@RequiredArgsConstructor
public class AdminMediaService {
    public static final Set<String> COVER_TYPES = Set.of("image/jpeg", "image/png");
    public static final Set<String> VIDEO_TYPES = Set.of("video/mp4");
    private static final Set<String> LIBRARY_TYPES =
            Set.of("image/jpeg", "image/png", "video/mp4", "video/webm", "application/pdf");
    private final DmsFileClient dms;

    /** Reads active DMS metadata. Search, type filters and ordering operate across the full scoped listing. */
    public List<Map<String, Object>> library(boolean picker) {
        Map<UUID, Map<String, Object>> assets = new LinkedHashMap<>();
        int index = 0;
        int pages;
        do {
            var page = dms.listActive(index++);
            pages = page.totalPages();
            for (var item : page.items()) {
                if (dms.eligible(item, LIBRARY_TYPES)
                        && (!picker || COVER_TYPES.contains(item.contentType()) || VIDEO_TYPES.contains(item.contentType()))) {
                    assets.put(item.id(), view(item));
                }
            }
        } while (index < pages);
        log.debug("Loaded scoped media library picker={} count={}", picker, assets.size());
        return List.copyOf(assets.values());
    }

    /** Uploads one file in the configured scope. DMS validates its contents and enforces storage policy. */
    public void upload(MultipartFile file, UUID actor) {
        if (file.isEmpty() || file.getSize() > 50L * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank() || name.length() > 255 || name.contains("/") || name.contains("\\")
                || name.chars().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        var uploaded = dms.upload(file);
        if (!dms.eligible(uploaded, LIBRARY_TYPES)) {
            throw new IllegalStateException("Unexpected DMS upload metadata.");
        }
        log.info("Uploaded scoped media actorId={} fileId={}", actor, uploaded.id());
    }

    /** Streams verified library media. Non-previewable formats are sent as attachments. */
    public void stream(UUID id, String range, boolean head, HttpServletResponse response) {
        var file = dms.requireEligibleFile(id, LIBRARY_TYPES);
        boolean video = file.contentType().startsWith("video/");
        if (!video && !COVER_TYPES.contains(file.contentType())) {
            response.setHeader("Content-Disposition", ContentDisposition.attachment().build().toString());
        }
        MediaService.deliver(dms, file, video, range, head, response);
        log.debug("Served scoped admin asset fileId={} status={}", id, response.getStatus());
    }

    /** Builds the same-origin URL used by the protected preview routes. */
    public static String url(UUID id) {
        return id == null ? "" : "/admin/media/" + id + "/content";
    }

    private static Map<String, Object> view(DmsFileMetadataResponse item) {
        String type = item.contentType().toLowerCase(Locale.ROOT);
        String kind = COVER_TYPES.contains(type) ? "image" : type.startsWith("video/") ? "video" : "other";
        String url = url(item.id());
        return Map.of("key", item.id().toString(), "name", item.originalFilename() == null ? item.id().toString() : item.originalFilename(),
                "kind", kind, "kindLabel", type, "mime", type, "url", url, "bytes", item.sizeBytes(),
                "thumb", kind.equals("image") ? url : "/images/hero-kids.webp", "seconds", "");
    }
}
