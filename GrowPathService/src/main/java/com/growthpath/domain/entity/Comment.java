package com.growthpath.domain.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * دیدگاه کاربر روی محتوا. وضعیت اولیه PENDING است و فقط APPROVED عمومی می‌شود.
 * حذف محتوا دیدگاه‌ها را در دیتابیس حذف می‌کند (ON DELETE CASCADE).
 */
@Entity
@Table(name = "comments")
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "content_id", nullable = false)
    private Content content;

    /** شناسه کاربر نویسنده از Auth؛ کاربر در دیتابیس Growth Path ذخیره نمی‌شود. */
    @Column(name = "author_user_id", nullable = false)
    private UUID authorUserId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CommentStatus status = CommentStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** تا پیش از بررسی مدیر خالی است. */
    @Column(name = "moderated_at")
    private Instant moderatedAt;

    /** شناسه مدیر بررسی‌کننده از Auth؛ تا پیش از بررسی خالی است. */
    @Column(name = "moderated_by")
    private UUID moderatedBy;

    @PrePersist
    void onPersist() {
        this.createdAt = Instant.now();
    }

    /** وضعیت‌های بررسی دیدگاه. */
    public enum CommentStatus {
        PENDING, APPROVED, REJECTED
    }

    /**
     * ثبت نتیجه بررسی مدیر؛ زمان و بررسی‌کننده همراه وضعیت تغییر می‌کنند تا ناسازگار نشوند.
     *
     * @param newStatus  APPROVED یا REJECTED
     * @param moderator  شناسه مدیر از Auth
     */
    public void moderate(CommentStatus newStatus, UUID moderator) {
        if (newStatus == CommentStatus.PENDING) {
            throw new IllegalArgumentException("Moderation result must be APPROVED or REJECTED");
        }
        this.status = newStatus;
        this.moderatedBy = moderator;
        this.moderatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Content getContent() { return content; }
    public void setContent(Content content) { this.content = content; }
    public UUID getAuthorUserId() { return authorUserId; }
    public void setAuthorUserId(UUID authorUserId) { this.authorUserId = authorUserId; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public CommentStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getModeratedAt() { return moderatedAt; }
    public UUID getModeratedBy() { return moderatedBy; }
}
