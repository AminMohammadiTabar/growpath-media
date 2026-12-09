package com.growthpath.domain.repository;

import com.growthpath.domain.entity.ContentLike;
import com.growthpath.domain.entity.ContentLikeId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** دسترسی به لایک‌ها؛ تعداد و وضعیت لایک کاربر جاری. */
public interface ContentLikeRepository extends JpaRepository<ContentLike, ContentLikeId> {

    /** تعداد لایک‌های محتوا بر اساس شناسه آن در کلید مرکب. */
    long countById_ContentId(Long contentId);

    /** لایک کاربر روی همان محتوا را با هر دو بخش کلید مرکب پیدا می‌کند. */
    Optional<ContentLike> findById_ContentIdAndId_UserId(Long contentId, UUID userId);

    /** حذف لایک (لغو) بدون بارگذاری کلید مرکب. */
    @Modifying
    @Query("DELETE FROM ContentLike cl WHERE cl.id.contentId = :contentId AND cl.id.userId = :userId")
    int deleteByContentIdAndUserId(@Param("contentId") Long contentId, @Param("userId") UUID userId);
}
