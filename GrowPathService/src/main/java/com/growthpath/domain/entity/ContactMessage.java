package com.growthpath.domain.entity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * پیام مراجع از فرم تماس عمومی.
 * داده خصوصی است: متن، تلفن و ایمیل نباید در لاگ یا toString ظاهر شوند؛ به همین دلیل toString بازنویسی نشده است.
 */
@Entity
@Table(name = "contact_messages")
@Getter
@Setter
public class ContactMessage {

    /** سقف یادداشت داخلی مطابق UI فعلی. */
    public static final int ADMIN_NOTE_MAX_LENGTH = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @Column(length = 320)
    private String email;

    /** کد {@code ConsultationType} یا {@code OTHER}؛ اعتبارسنجی در لایه Service. */
    @Column(name = "subject_code", nullable = false, length = 50)
    private String subjectCode;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ContactStatus status = ContactStatus.NEW;

    @Column(name = "admin_note", length = ADMIN_NOTE_MAX_LENGTH)
    private String adminNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    @Setter(AccessLevel.NONE)
    private Instant updatedAt;

    /** شناسه مدیر آخرین تغییردهنده از Auth. */
    @Column(name = "updated_by")
    private UUID updatedBy;

    @PrePersist
    void onPersist() {
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    /** وضعیت پیگیری پیام: جدید، در حال پیگیری، پاسخ داده‌شده. */
    public enum ContactStatus {
        NEW, IN_PROGRESS, RESOLVED
    }

    /** @throws IllegalArgumentException اگر یادداشت از سقف ۱۰۰۰ نویسه بیشتر باشد */
    public void setAdminNote(String adminNote) {
        if (adminNote != null && adminNote.length() > ADMIN_NOTE_MAX_LENGTH) {
            throw new IllegalArgumentException("adminNote exceeds " + ADMIN_NOTE_MAX_LENGTH + " characters");
        }
        this.adminNote = adminNote;
    }
}
