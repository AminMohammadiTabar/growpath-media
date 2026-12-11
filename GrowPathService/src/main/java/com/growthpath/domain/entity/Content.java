package com.growthpath.domain.entity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * جدول مشترک مقالات، اخبار و ویدئوها.
 * حذف سلسله‌مراتبی (CASCADE) برای دیدگاه‌ها، لایک‌ها، بازدیدها و برچسب‌ها.
 */
@Entity
@Table(name = "contents")
@Getter
@Setter
public class Content {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 20)
    private ContentType contentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContentStatus status = ContentStatus.DRAFT;

    @Column(nullable = false, length = 200)
    private String title;

    /** slug یکتا در کل سیستم برای URL عمومی */
    @Column(nullable = false, unique = true, length = 250)
    private String slug;

    @Column(columnDefinition = "TEXT")
    private String summary;

    /** متن کامل برای ARTICLE/NEWS، توضیحات اختیاری برای VIDEO */
    @Column(columnDefinition = "TEXT")
    private String body;

    @Column(name = "seo_title", length = 120)
    private String seoTitle;

    @Column(name = "seo_description", length = 300)
    private String seoDescription;

    /** شناسه فایل کاور در DMS */
    @Column(name = "cover_document_id")
    private UUID coverDocumentId;

    /** شناسه فایل ویدئو در DMS (فقط برای VIDEO) */
    @Column(name = "video_document_id")
    private UUID videoDocumentId;

    /** مدت ویدئو به ثانیه (فقط برای VIDEO) */
    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    /** زمان اولین انتشار؛ NULL برای محتوای منتشرنشده */
    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    @Setter(AccessLevel.NONE)
    private Instant updatedAt;

    /** شناسه کاربر ایجادکننده از Auth */
    @Column(name = "created_by")
    private UUID createdBy;

    /** شناسه کاربر آخرین تغییردهنده از Auth */
    @Column(name = "updated_by")
    private UUID updatedBy;

    @ManyToMany
    @JoinTable(
        name = "content_tags",
        joinColumns = @JoinColumn(name = "content_id"),
        inverseJoinColumns = @JoinColumn(name = "tag_id")
    )
    private Set<Tag> tags = new HashSet<>();

    @PrePersist
    void onPersist() {
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public enum ContentType {
        ARTICLE, NEWS, VIDEO
    }

    public enum ContentStatus {
        DRAFT, PUBLISHED, ARCHIVED
    }
}
