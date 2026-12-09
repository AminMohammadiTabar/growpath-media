package com.growthpath.domain.repository;

import com.growthpath.domain.entity.Comment;
import com.growthpath.domain.entity.Comment.CommentStatus;
import com.growthpath.domain.entity.Content.ContentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** دسترسی به دیدگاه‌ها؛ شمارش برای داشبورد و فهرست‌های مدیریت. */
public interface CommentRepository extends JpaRepository<Comment, Long> {

    /** دیدگاه‌های تأییدشده یک محتوا برای صفحه عمومی جزئیات. */
    Page<Comment> findByContentIdAndStatusOrderByCreatedAtDesc(Long contentId, CommentStatus status, Pageable pageable);

    /** جست‌وجوی متن دیدگاه یا عنوان محتوا در همه نوع‌های محتوا. */
    default Page<Comment> search(CommentStatus status, String query, Pageable pageable) {
        return search(status, null, query, List.of(), pageable);
    }

    /** فیلتر نوع و وضعیت، با جست‌وجوی متن، عنوان یا شناسه نویسندگان منطبق در Auth. */
    @Query("""
            SELECT cm FROM Comment cm
            WHERE (:status IS NULL OR cm.status = :status)
              AND (:type IS NULL OR cm.content.contentType = :type)
              AND (LOCATE(
                  CAST(FUNCTION('growthpath_search_text', :q) AS String),
                  CAST(FUNCTION('growthpath_search_text', CONCAT(cm.body, ' ', cm.content.title)) AS String)
              ) > 0 OR cm.authorUserId IN :authorIds)
            """)
    Page<Comment> search(@Param("status") CommentStatus status,
                         @Param("type") ContentType type,
                         @Param("q") String q,
                         @Param("authorIds") Collection<UUID> authorIds,
                         Pageable pageable);

    long countByStatus(CommentStatus status);

    long countByContentId(Long contentId);

    long countByContentIdAndStatus(Long contentId, CommentStatus status);
}
