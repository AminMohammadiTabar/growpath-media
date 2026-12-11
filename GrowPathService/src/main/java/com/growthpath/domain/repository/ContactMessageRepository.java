package com.growthpath.domain.repository;

import com.growthpath.domain.entity.ContactMessage;
import com.growthpath.domain.entity.ContactMessage.ContactStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/** دسترسی به پیام‌های تماس؛ داده خصوصی است و در لاگ ثبت نمی‌شود. */
public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {

    /** جست‌وجوی متن و کد ذخیره‌شده موضوع در صندوق پیام. */
    default Page<ContactMessage> search(ContactStatus status, String query, Pageable pageable) {
        return search(status, query, List.of(), pageable);
    }

    /** جست‌وجوی نام، ایمیل، موضوع و متن، با کدهای موضوع منطبق با برچسب نمایش. */
    @Query("""
            SELECT m FROM ContactMessage m
            WHERE (:status IS NULL OR m.status = :status)
              AND (LOCATE(
                  CAST(FUNCTION('growthpath_search_text', :q) AS String),
                  CAST(FUNCTION('growthpath_search_text', CONCAT(
                      m.fullName, ' ', COALESCE(m.email, ''), ' ', m.subjectCode, ' ', m.body
                  )) AS String)
              ) > 0 OR m.subjectCode IN :subjectCodes)
            """)
    Page<ContactMessage> search(@Param("status") ContactStatus status,
                                @Param("q") String q,
                                @Param("subjectCodes") Collection<String> subjectCodes,
                                Pageable pageable);

    long countByStatus(ContactStatus status);

    /** کارت و فهرست پیام‌های اخیر داشبورد. */
    List<ContactMessage> findTop5ByOrderByCreatedAtDesc();
}
