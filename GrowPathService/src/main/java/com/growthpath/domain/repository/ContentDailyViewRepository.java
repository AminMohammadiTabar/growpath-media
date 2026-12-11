package com.growthpath.domain.repository;

import com.growthpath.domain.entity.ContentDailyView;
import com.growthpath.domain.entity.ContentDailyViewId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

/** دسترسی به شمارنده‌های بازدید روزانه؛ افزایش اتمیک و جمع روزانه برای نمودار. */
public interface ContentDailyViewRepository extends JpaRepository<ContentDailyView, ContentDailyViewId> {

    /** افزایش اتمیک شمارنده؛ اگر ردیف نباشد اثر نمی‌گذارد و فراخواننده باید ردیف بسازد. */
    @Modifying
    @Query("""
            UPDATE ContentDailyView v
            SET v.viewCount = v.viewCount + 1
            WHERE v.id.contentId = :contentId AND v.id.viewDate = :viewDate
            """)
    int incrementViewCount(@Param("contentId") Long contentId, @Param("viewDate") LocalDate viewDate);

    /** جمع بازدید کل یک محتوا. */
    @Query("SELECT COALESCE(SUM(v.viewCount), 0) FROM ContentDailyView v WHERE v.id.contentId = :contentId")
    long sumViewCountByContentId(@Param("contentId") Long contentId);

    /** بازدیدهای روزانه کل سایت برای نمودار ۳۰ روزه داشبورد. */
    @Query("""
            SELECT v.id.viewDate AS day, SUM(v.viewCount) AS total
            FROM ContentDailyView v
            WHERE v.id.viewDate >= :from
            GROUP BY v.id.viewDate
            ORDER BY v.id.viewDate
            """)
    List<DailyViewTotal> sumViewTotalsSince(@Param("from") LocalDate from);

    /** سطر نتیجه نمودار: روز و جمع بازدید همان روز. */
    interface DailyViewTotal {
        LocalDate getDay();
        Long getTotal();
    }
}
