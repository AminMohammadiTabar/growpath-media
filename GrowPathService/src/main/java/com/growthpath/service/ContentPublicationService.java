package com.growthpath.service;

import com.growthpath.domain.entity.Content.ContentStatus;
import com.growthpath.domain.entity.Content.ContentType;
import com.growthpath.domain.repository.ContentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Publishes persisted content after the required media checks. */
@Service
public class ContentPublicationService {

    private final ContentRepository contents;
    private final DmsVideoPublicationCheck videos;

    /** Creates the publication service with the repository and the DMS metadata check. */
    public ContentPublicationService(ContentRepository contents, DmsVideoPublicationCheck videos) {
        this.contents = contents;
        this.videos = videos;
    }

    /**
     * Publishes saved content for an already authorized actor and preserves its first publication date.
     * Video publication requires an eligible, active file in DMS.
     *
     * @throws IllegalArgumentException if the content or required video is missing or invalid
     * @throws IllegalStateException if the DMS check cannot be performed
     */
    @Transactional
    public void publish(long contentId, UUID actorId) {
        Objects.requireNonNull(actorId, "An authorized actor is required.");
        var content = contents.findForPublication(contentId)
                .orElseThrow(() -> new IllegalArgumentException("Content does not exist."));

        if (content.getContentType() == ContentType.VIDEO) {
            if (content.getVideoDocumentId() == null) {
                throw new IllegalArgumentException("A video file is required for publication.");
            }
            videos.requirePublishableVideo(content.getVideoDocumentId());
        }
        if (content.getPublishedAt() == null) {
            content.setPublishedAt(Instant.now());
        }
        content.setStatus(ContentStatus.PUBLISHED);
        content.setUpdatedBy(actorId);
    }
}
