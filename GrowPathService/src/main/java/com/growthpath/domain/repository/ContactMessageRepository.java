package com.growthpath.domain.repository;

import com.growthpath.domain.entity.ContactMessage;
import com.growthpath.domain.entity.ContactMessage.ContactStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** دسترسی به پیام‌های تماس؛ داده خصوصی است و در لاگ ثبت نمی‌شود. */
public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {

    /** فهرست صندوق پیام پنل با فیلتر وضعیت و جست‌وجوی نام/متن. */
    @Query("""
            SELECT m FROM ContactMessage m
            WHERE (:status IS NULL OR m.status = :status)
              AND (COALESCE(:q, '') = '' OR LOWER(m.fullName) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<ContactMessage> search(@Param("status") ContactStatus status,
                                @Param("q") String q,
                                Pageable pageable);

    long countByStatus(ContactStatus status);

    /** کارت و فهرست پیام‌های اخیر داشبورد. */
    List<ContactMessage> findTop5ByOrderByCreatedAtDesc();
}
