package com.growthpath.domain.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * لایک کاربر روی محتوا. لغو لایک همین ردیف را حذف می‌کند.
 * محتوا با شناسه نگاشت شده و رابطه شیء ندارد تا لایک بدون بارگذاری محتوا ثبت شود.
 */
@Entity
@Table(name = "content_likes")
public class ContentLike {

    @EmbeddedId
    private ContentLikeId id;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ContentLike() {
        // JPA
    }

    public ContentLike(Long contentId, UUID userId) {
        this.id = new ContentLikeId(contentId, userId);
    }

    @PrePersist
    void onPersist() {
        this.createdAt = Instant.now();
    }

    public ContentLikeId getId() { return id; }
    public Instant getCreatedAt() { return createdAt; }
}
