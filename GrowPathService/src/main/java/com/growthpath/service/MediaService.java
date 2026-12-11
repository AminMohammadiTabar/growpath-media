package com.growthpath.service;

import com.growthpath.client.dms.DmsFileClient;
import com.growthpath.domain.entity.Content;
import com.growthpath.dto.request.MediaSearchRequest;
import com.growthpath.dto.response.DmsFileMetadataResponse;
import com.growthpath.dto.response.MediaListing;
import com.growthpath.repository.ContentRepository;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static com.growthpath.domain.entity.Content.ContentStatus.PUBLISHED;
import static com.growthpath.domain.entity.Content.ContentType.VIDEO;

/** Reads public videos and enforces publication and file eligibility before delivering their assets. */
@Service
@Slf4j
@RequiredArgsConstructor
public class MediaService {
    private static final int PAGE_SIZE = 6;
    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "publishedAt", "id");
    private static final Set<String> VIDEO_TYPES = Set.of("video/mp4");
    private static final Set<String> COVER_TYPES = Set.of("image/jpeg", "image/png");

    private final ContentRepository contents;
    private final DmsFileClient dms;

    /** Pages through published videos and returns the categories available in the gallery. */
    @Transactional(readOnly = true)
    public MediaListing getPublishedVideos(MediaSearchRequest request) {
        int index = Math.clamp(request.pageNumber(), 1, Integer.MAX_VALUE / PAGE_SIZE) - 1;
        var page = contents.findPublishedVideos(request.categoryId(), PageRequest.of(index, PAGE_SIZE, NEWEST));
        int lastIndex = Math.max(0, page.getTotalPages() - 1);
        if (index > lastIndex) {
            page = contents.findPublishedVideos(request.categoryId(), PageRequest.of(lastIndex, PAGE_SIZE, NEWEST));
        }
        var categories = contents.findPublishedCategories(List.of(VIDEO), PUBLISHED).stream()
                .map(category -> new MediaListing.CategoryOption(category.getId(), category.getName()))
                .toList();
        log.debug("Loaded public video gallery categoryId={} page={} count={}",
                request.categoryId(), page.getNumber() + 1, page.getNumberOfElements());
        return new MediaListing(page.map(MediaService::card).getContent(), categories,
                page.getNumber() + 1, page.hasPrevious(), page.hasNext());
    }

    /** Serves the published video's MP4 and supports a single HTTP byte range for seeking. */
    public void streamVideo(long id, String range, boolean head, HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        var video = publishedVideo(id);
        stream(id, video.getVideoDocumentId(), VIDEO_TYPES, range, head, response);
    }

    /** Serves the published video's optional PNG or JPEG cover. */
    public void streamCover(long id, boolean head, HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        var video = publishedVideo(id);
        stream(id, video.getCoverDocumentId(), COVER_TYPES, null, head, response);
    }

    private Content publishedVideo(long id) {
        return contents.findByIdAndContentTypeAndStatus(id, VIDEO, PUBLISHED).orElseThrow(() -> {
            log.debug("Public video not found contentId={}", id);
            return new ResponseStatusException(HttpStatus.NOT_FOUND);
        });
    }

    private void stream(long id, UUID documentId, Set<String> types, String range, boolean head,
                        HttpServletResponse response) {
        try {
            var file = dms.requireEligibleFile(documentId, types);
            deliver(dms, file, VIDEO_TYPES.equals(types), range, head, response);
            log.debug("Served public media contentId={} status={}", id, response.getStatus());
        } catch (IllegalArgumentException unavailable) {
            log.debug("Public media asset unavailable contentId={}", id);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        } catch (IllegalStateException | RestClientException failed) {
            log.warn("Public media delivery failed contentId={} committed={}", id, response.isCommitted());
            if (!response.isCommitted()) {
                response.resetBuffer();
                response.setHeader(HttpHeaders.CONTENT_LENGTH, null);
                response.setHeader(HttpHeaders.CONTENT_RANGE, null);
                response.setContentType(null);
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
            }
        }
    }

    // Both admin and public controllers serve bytes only after their respective authorization checks.
    static void deliver(DmsFileClient dms, DmsFileMetadataResponse file, boolean video, String range,
                        boolean head, HttpServletResponse response) {
        response.setHeader("X-Content-Type-Options", "nosniff");
        if (video) {
            response.setHeader(HttpHeaders.ACCEPT_RANGES, "bytes");
        }
        if (head) {
            response.setContentType(file.contentType());
            response.setContentLengthLong(file.sizeBytes());
            return;
        }
        var requested = normalizedRange(video ? range : null, file, response);
        if (response.getStatus() != 416) {
            dms.streamContent(file, requested, response);
        }
    }

    // Normalize the range against verified file metadata and reject multipart requests.
    private static DmsFileClient.ByteRange normalizedRange(String range, DmsFileMetadataResponse file,
                                                            HttpServletResponse response) {
        if (range == null) {
            return null;
        }
        try {
            var ranges = HttpRange.parseRanges(range);
            if (ranges.size() == 1) {
                var bytes = ranges.getFirst();
                long start = bytes.getRangeStart(file.sizeBytes());
                long end = bytes.getRangeEnd(file.sizeBytes());
                if (start <= end) {
                    return new DmsFileClient.ByteRange(start, end, file.sizeBytes());
                }
            }
        } catch (IllegalArgumentException invalidRange) {
            // Invalid syntax and unsatisfiable ranges use the same HTTP status.
        }
        response.setStatus(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE.value());
        response.setHeader(HttpHeaders.CONTENT_RANGE, "bytes */" + file.sizeBytes());
        return null;
    }

    private static MediaListing.Card card(Content video) {
        var category = video.getCategory();
        var seconds = video.getDurationSeconds();
        String duration = seconds == null ? "" : String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
        return new MediaListing.Card(video.getId(), video.getTitle(), video.getSummary(),
                category == null ? "" : category.getName(), duration, video.getCoverDocumentId() != null);
    }
}
