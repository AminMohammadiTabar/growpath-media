package com.growthpath.domain.repository;

import com.growthpath.domain.entity.Comment;
import com.growthpath.domain.entity.Comment.CommentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** دسترسی به دیدگاه‌ها؛ شمارش برای داشبورد و فهرست‌های مدیریت. */
public interface CommentRepository extends JpaRepository<Comment, Long> {

    /** دیدگاه‌های تأییدشده یک محتوا برای صفحه عمومی جزئیات. */
    Page<Comment> findByContentIdAndStatusOrderByCreatedAtDesc(Long contentId, CommentStatus status, Pageable pageable);

    /** فهرست مدیریت با فیلتر وضعیت و جست‌وجوی متن. */
    @Query("""
            SELECT cm FROM Comment cm
            WHERE (:status IS NULL OR cm.status = :status)
              AND (COALESCE(:q, '') = '' OR LOWER(cm.body) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<Comment> search(@Param("status") CommentStatus status,
                         @Param("q") String q,
                         Pageable pageable);

    long countByStatus(CommentStatus status);

    long countByContentId(Long contentId);

    long countByContentIdAndStatus(Long contentId, CommentStatus status);
}
