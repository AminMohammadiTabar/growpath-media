package com.growthpath.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** کلید مرکب {@code (content_id, user_id)}؛ تضمین حداکثر یک لایک برای هر کاربر و محتوا. */
@Embeddable
public class ContentLikeId implements Serializable {

    @Column(name = "content_id", nullable = false)
    private Long contentId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    protected ContentLikeId() {
        // JPA
    }

    public ContentLikeId(Long contentId, UUID userId) {
        this.contentId = contentId;
        this.userId = userId;
    }

    public Long getContentId() { return contentId; }
    public UUID getUserId() { return userId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ContentLikeId other)) return false;
        return Objects.equals(contentId, other.contentId) && Objects.equals(userId, other.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contentId, userId);
    }
}
