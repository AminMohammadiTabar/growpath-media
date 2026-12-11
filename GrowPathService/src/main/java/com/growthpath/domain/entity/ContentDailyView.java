package com.growthpath.domain.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * شمارنده بازدید روزانه یک محتوا برای نمایش تعداد بازدید و نمودار ۳۰ روزه داشبورد.
 * افزایش شمارنده باید اتمی و با کوئری UPDATE انجام شود، نه خواندن و نوشتن در حافظه.
 */
@Entity
@Table(name = "content_daily_views")
public class ContentDailyView {

    @EmbeddedId
    private ContentDailyViewId id;

    /** نامنفی؛ قید CHECK در دیتابیس نیز اعمال می‌شود. */
    @Column(name = "view_count", nullable = false)
    private long viewCount;

    protected ContentDailyView() {
        // JPA
    }

    public ContentDailyView(Long contentId, LocalDate viewDate, long viewCount) {
        if (viewCount < 0) {
            throw new IllegalArgumentException("viewCount must be non-negative");
        }
        this.id = new ContentDailyViewId(contentId, viewDate);
        this.viewCount = viewCount;
    }

    public ContentDailyViewId getId() { return id; }
    public long getViewCount() { return viewCount; }
}
