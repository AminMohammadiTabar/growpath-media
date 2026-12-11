package com.growthpath.domain.entity;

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
public class Content {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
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
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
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

    // Getters and setters
    public Long getId() { return id; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public ContentType getContentType() { return contentType; }
    public void setContentType(ContentType contentType) { this.contentType = contentType; }
    public ContentStatus getStatus() { return status; }
    public void setStatus(ContentStatus status) { this.status = status; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public String getSeoTitle() { return seoTitle; }
    public void setSeoTitle(String seoTitle) { this.seoTitle = seoTitle; }
    public String getSeoDescription() { return seoDescription; }
    public void setSeoDescription(String seoDescription) { this.seoDescription = seoDescription; }
    public UUID getCoverDocumentId() { return coverDocumentId; }
    public void setCoverDocumentId(UUID coverDocumentId) { this.coverDocumentId = coverDocumentId; }
    public UUID getVideoDocumentId() { return videoDocumentId; }
    public void setVideoDocumentId(UUID videoDocumentId) { this.videoDocumentId = videoDocumentId; }
    public Integer getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(Integer durationSeconds) { this.durationSeconds = durationSeconds; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }
    public UUID getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(UUID updatedBy) { this.updatedBy = updatedBy; }
    public Set<Tag> getTags() { return tags; }
    public void setTags(Set<Tag> tags) { this.tags = tags; }
}
