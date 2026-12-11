package com.growthpath.service;

import com.growthpath.client.dms.DmsFileClient;
import com.growthpath.domain.entity.Category;
import com.growthpath.domain.entity.Content;
import com.growthpath.domain.entity.Content.ContentStatus;
import com.growthpath.dto.request.VideoEditRequest;
import com.growthpath.repository.CategoryRepository;
import com.growthpath.repository.ContentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static com.growthpath.domain.entity.Content.ContentStatus.*;
import static com.growthpath.domain.entity.Content.ContentType.VIDEO;

/** Persists video posts and uses the same publication transaction as the public gallery. */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminVideoService {
    private static final Map<ContentStatus, String> LABELS =
            Map.of(DRAFT, "پیش‌نویس", PUBLISHED, "منتشر شده", ARCHIVED, "بایگانی شده");
    private final ContentRepository contents;
    private final CategoryRepository categories;
    private final ContentPublicationService publication;
    private final DmsFileClient dms;
    private final JdbcTemplate jdbc;

    /** Reads persisted video rows and their current interaction counters. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> list() {
        var counts = counts(null);
        var rows = contents.findAllByContentTypeOrderByUpdatedAtDescIdDesc(VIDEO).stream().map(content -> {
            var row = view(content);
            row.putAll(counts.getOrDefault(content.getId(), Map.of("views", 0L, "likes", 0L, "comments", 0L)));
            return row;
        }).toList();
        log.debug("Loaded admin videos count={}", rows.size());
        return rows;
    }

    private Map<Long, Map<String, Long>> counts(Long id) {
        var sql = """
                SELECT c.id,
                   (SELECT COALESCE(SUM(v.view_count), 0) FROM content_daily_views v WHERE v.content_id = c.id) AS views,
                   (SELECT COUNT(*) FROM content_likes l WHERE l.content_id = c.id) AS likes,
                   (SELECT COUNT(*) FROM comments m WHERE m.content_id = c.id) AS comments
                FROM contents c WHERE c.content_type = 'VIDEO'
                """;
        return jdbc.query(id == null ? sql : sql + " AND c.id = ?", rs -> {
            Map<Long, Map<String, Long>> result = new LinkedHashMap<>();
            while (rs.next()) {
                result.put(rs.getLong("id"), Map.of("views", rs.getLong("views"),
                        "likes", rs.getLong("likes"), "comments", rs.getLong("comments")));
            }
            return result;
        }, id == null ? new Object[0] : new Object[]{id});
    }

    /** Returns the selected video or an empty editor model for create. */
    @Transactional(readOnly = true)
    public Map<String, Object> editor(long id) {
        var content = id == 0 ? new Content() : contents.findByIdAndContentType(id, VIDEO)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        log.debug("Loaded admin video editor contentId={}", id);
        var row = view(content);
        if (id != 0) {
            row.putAll(counts(id).getOrDefault(id, Map.of("views", 0L, "likes", 0L, "comments", 0L)));
        }
        return row;
    }

    /** Returns the shared category catalogue with the current selection. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> categoryOptions(Object selectedId, boolean editor) {
        var options = categories.findAll(Sort.by("name", "id")).stream()
                .map(category -> Map.<String, Object>of("value", editor ? category.getId() : category.getName(),
                        "label", category.getName(), "selected", category.getId().equals(selectedId))).toList();
        log.debug("Loaded video categories count={}", options.size());
        return options;
    }

    /** Validates file references and saves draft or publication atomically. */
    @Transactional
    public long save(VideoEditRequest request, UUID actor) {
        String title = request.title() == null ? "" : request.title().strip();
        if (title.isBlank() || title.length() > 200 || tooLong(request.summary(), 500) || tooLong(request.body(), 50000)
                || (request.status() != DRAFT && request.status() != PUBLISHED)
                || request.duration() < 0 || request.duration() > 86400
                || (request.videoKey() == null && (request.duration() != 0 || request.status() == PUBLISHED))) {
            throw new IllegalArgumentException("Invalid video fields.");
        }
        var category = categories.findById(request.category())
                .orElseThrow(() -> new IllegalArgumentException("Unknown video category."));
        var video = request.id() == 0 ? new Content() : locked(request.id());
        if (request.status() == DRAFT && request.videoKey() != null) {
            dms.requirePublishableVideo(request.videoKey());
        }
        if (request.coverKey() != null) {
            dms.requireEligibleFile(request.coverKey(), AdminMediaService.COVER_TYPES);
        }
        if (request.id() == 0) {
            video.setContentType(VIDEO);
            video.setSlug(UUID.randomUUID().toString());
            video.setCreatedBy(actor);
        }
        video.setTitle(title);
        video.setCategory(category);
        video.setSummary(request.summary());
        video.setBody(request.body());
        video.setVideoDocumentId(request.videoKey());
        video.setCoverDocumentId(request.coverKey());
        video.setDurationSeconds(request.duration() == 0 ? null : request.duration());
        // Flush a valid draft before publication so the same lock and validation rules apply to new rows.
        video.setStatus(DRAFT);
        video.setUpdatedBy(actor);
        contents.saveAndFlush(video);
        if (request.status() == PUBLISHED) {
            publication.publish(video.getId(), actor);
        }
        log.info("Saved video contentId={} actorId={} status={}", video.getId(), actor, request.status());
        return video.getId();
    }

    /** Changes publication state or removes a post while leaving shared DMS files intact. */
    @Transactional
    public void change(long id, String action, ContentStatus status, UUID actor) {
        var video = locked(id);
        switch (action) {
            case "delete" -> contents.delete(video);
            case "archive" -> setStatus(video, ARCHIVED, actor);
            case "status" -> {
                if (status == null) {
                    throw new IllegalArgumentException("A video status is required.");
                }
                if (status == PUBLISHED) {
                    publication.publish(id, actor);
                } else {
                    setStatus(video, status, actor);
                }
            }
            default -> throw new IllegalArgumentException("Unknown video action.");
        }
        log.info("Changed video contentId={} actorId={} action={} status={}", id, actor, action, status);
    }

    /** Adds a category to the shared persisted catalogue. */
    public void addCategory(String name, UUID actor) {
        String label = name.strip();
        if (label.isBlank() || label.length() > 60 || categories.existsByNameIgnoreCase(label)) {
            throw new IllegalArgumentException("Invalid or duplicate category name.");
        }
        var category = new Category();
        category.setName(label);
        try {
            categories.saveAndFlush(category);
        } catch (DataIntegrityViolationException duplicate) {
            throw new IllegalArgumentException("Category already exists.");
        }
        log.info("Created video category categoryId={} actorId={}", category.getId(), actor);
    }

    private Content locked(long id) {
        return contents.findForPublication(id).filter(content -> content.getContentType() == VIDEO)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static void setStatus(Content video, ContentStatus status, UUID actor) {
        video.setStatus(status);
        video.setUpdatedBy(actor);
    }

    private static boolean tooLong(String value, int maximum) {
        return value != null && value.length() > maximum;
    }

    private static Map<String, Object> view(Content video) {
        var row = new LinkedHashMap<String, Object>();
        var category = video.getCategory();
        var duration = video.getDurationSeconds();
        row.put("id", video.getId() == null ? 0 : video.getId());
        row.put("title", Objects.toString(video.getTitle(), ""));
        row.put("category", category == null ? "" : category.getName());
        row.put("categoryId", category == null ? null : category.getId());
        row.put("summary", Objects.toString(video.getSummary(), ""));
        row.put("body", Objects.toString(video.getBody(), ""));
        row.put("status", video.getStatus().name());
        row.put("statusLabel", LABELS.get(video.getStatus()));
        row.put("videoKey", Objects.toString(video.getVideoDocumentId(), ""));
        row.put("coverKey", Objects.toString(video.getCoverDocumentId(), ""));
        row.put("videoName", video.getVideoDocumentId() == null ? "" : "ویدئوی انتخاب‌شده");
        row.put("coverName", video.getCoverDocumentId() == null ? "" : "کاور انتخاب‌شده");
        row.put("videoUrl", AdminMediaService.url(video.getVideoDocumentId()));
        row.put("coverUrl", AdminMediaService.url(video.getCoverDocumentId()));
        row.put("duration", duration == null ? 0 : duration);
        row.put("durationLabel", duration == null ? "—" : String.format(Locale.ROOT, "%02d:%02d", duration / 60, duration % 60));
        row.put("date", video.getPublishedAt() == null ? "—" : video.getPublishedAt().atOffset(ZoneOffset.UTC).toLocalDate());
        return row;
    }
}
