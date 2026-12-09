package com.growthpath.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

/** کلید مرکب {@code (content_id, view_date)}؛ یک ردیف برای هر محتوا در هر روز. */
@Embeddable
public class ContentDailyViewId implements Serializable {

    @Column(name = "content_id", nullable = false)
    private Long contentId;

    @Column(name = "view_date", nullable = false)
    private LocalDate viewDate;

    protected ContentDailyViewId() {
        // JPA
    }

    public ContentDailyViewId(Long contentId, LocalDate viewDate) {
        this.contentId = contentId;
        this.viewDate = viewDate;
    }

    public Long getContentId() { return contentId; }
    public LocalDate getViewDate() { return viewDate; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ContentDailyViewId other)) return false;
        return Objects.equals(contentId, other.contentId) && Objects.equals(viewDate, other.viewDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contentId, viewDate);
    }
}
