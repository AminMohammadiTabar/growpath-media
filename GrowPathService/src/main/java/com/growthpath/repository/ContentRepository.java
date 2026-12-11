package com.growthpath.repository;

import com.growthpath.domain.entity.Category;
import com.growthpath.domain.entity.Content;
import com.growthpath.domain.entity.Content.ContentType;
import com.growthpath.domain.entity.Content.ContentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** دسترسی به جدول محتوا؛ شمارش وضعیت‌ها و صفحات فیلترشده برای مدیریت و سایت عمومی. */
public interface ContentRepository extends JpaRepository<Content, Long> {

    Optional<Content> findBySlug(String slug);

    /** Finds an admin record of the expected content type. */
    Optional<Content> findByIdAndContentType(long id, ContentType type);

    /** Loads categories with the video table rows for the shared admin filters. */
    @EntityGraph(attributePaths = "category")
    List<Content> findAllByContentTypeOrderByUpdatedAtDescIdDesc(ContentType type);

    /** The public asset routes only resolve content that is still published and of the expected type. */
    Optional<Content> findByIdAndContentTypeAndStatus(long id, ContentType type, ContentStatus status);

    /** Pages the published video gallery without loading any DMS file data. */
    @EntityGraph(attributePaths = "category")
    @Query("""
            SELECT c FROM Content c
            WHERE c.contentType = com.growthpath.domain.entity.Content.ContentType.VIDEO
              AND c.status = com.growthpath.domain.entity.Content.ContentStatus.PUBLISHED
              AND (:categoryId IS NULL OR c.category.id = :categoryId)
            """)
    Page<Content> findPublishedVideos(@Param("categoryId") Long categoryId, Pageable pageable);

    /** Locks the row so a concurrent edit cannot replace the video during publication validation. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Content c WHERE c.id = :id")
    Optional<Content> findForPublication(@Param("id") long id);

    /** صفحه عمومی: فقط محتوای منتشرشده از نوع خواسته‌شده. */
    Page<Content> findByContentTypeAndStatusOrderByPublishedAtDesc(
            ContentType contentType, ContentStatus status, Pageable pageable);

    /** فهرست مدیریت: جست‌وجوی عنوان/خلاصه در همه انواع یا نوع مشخص. */
    @Query("""
            SELECT c FROM Content c
            WHERE (:type IS NULL OR c.contentType = :type)
              AND (:status IS NULL OR c.status = :status)
              AND (:categoryId IS NULL OR c.category.id = :categoryId)
              AND LOCATE(
                  CAST(FUNCTION('growthpath_search_text', :q) AS String),
                  CAST(FUNCTION('growthpath_search_text', CONCAT(c.title, ' ', COALESCE(c.summary, ''))) AS String)
              ) > 0
            """)
    Page<Content> search(@Param("type") ContentType type,
                         @Param("status") ContentStatus status,
                         @Param("categoryId") Long categoryId,
                         @Param("q") String q,
                         Pageable pageable);

    /** Public search across the requested types with category loaded for each card. */
    @EntityGraph(attributePaths = "category")
    @Query("""
            SELECT c FROM Content c
            WHERE c.contentType IN :types AND c.status = :status
              AND (:categoryId IS NULL OR c.category.id = :categoryId)
              AND LOCATE(
                  CAST(FUNCTION('growthpath_search_text', :q) AS String),
                  CAST(FUNCTION('growthpath_search_text', CONCAT(c.title, ' ', COALESCE(c.summary, ''))) AS String)
              ) > 0
            """)
    Page<Content> searchPublishedArticles(@Param("types") List<ContentType> types,
                                          @Param("status") ContentStatus status,
                                          @Param("categoryId") Long categoryId,
                                          @Param("q") String query, Pageable pageable);

    /** Only expose categories that have visible content in this part of the site. */
    @Query("""
            SELECT DISTINCT category FROM Content c JOIN c.category category
            WHERE c.contentType IN :types AND c.status = :status
            ORDER BY category.name, category.id
            """)
    List<Category> findPublishedCategories(@Param("types") List<ContentType> types,
                                           @Param("status") ContentStatus status);

    /** شمارش هر وضعیت برای کارت‌های آماری داشبورد و مدیریت. */
    long countByContentTypeAndStatus(ContentType type, ContentStatus status);

    long countByStatus(ContentStatus status);

    /** آخرین محتواهای منتشرشده برای صفحه خانه. */
    List<Content> findTop6ByContentTypeAndStatusOrderByPublishedAtDesc(
            ContentType type, ContentStatus status);

    /** Latest item across the given types, with a deterministic tie-break for equal publication times. */
    Optional<Content> findFirstByContentTypeInAndStatusOrderByPublishedAtDescIdDesc(
            List<ContentType> contentTypes, ContentStatus status);

    /** بررسی یکتایی slug پیش از ذخیره. */
    boolean existsBySlug(String slug);
}
