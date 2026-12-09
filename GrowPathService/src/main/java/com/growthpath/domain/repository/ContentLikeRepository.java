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

    long countByContentId(Long contentId);

    Optional<ContentLike> findByContentIdAndUserId(Long contentId, UUID userId);

    /** حذف لایک (لغو) بدون بارگذاری کلید مرکب. */
    @Modifying
    @Query("DELETE FROM ContentLike cl WHERE cl.id.contentId = :contentId AND cl.id.userId = :userId")
    int deleteByContentIdAndUserId(@Param("contentId") Long contentId, @Param("userId") UUID userId);
}
