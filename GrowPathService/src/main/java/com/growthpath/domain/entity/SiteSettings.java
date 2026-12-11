package com.growthpath.domain.entity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * تنظیمات سراسری سایت؛ فقط یک ردیف با {@code id = 1} (قید CHECK در DDL).
 * فقط فیلدهای چهار تب مصوب را دارد؛ نام برند «مسیر رشد» ثابت است و اینجا ذخیره نمی‌شود.
 * فایل‌ها فقط به‌صورت شناسه DMS نگهداری می‌شوند و اعتبارنامه ایمیل در پیکربندی سرور است.
 */
@Entity
@Table(name = "site_settings")
@Getter
@Setter
public class SiteSettings {

    /** شناسه ثابت تنها ردیف تنظیمات. */
    public static final short SINGLETON_ID = 1;

    // Keep the address syntax aligned with the form's email input and the V2 database constraint.
    private static final Pattern EMAIL_ADDRESS = Pattern.compile(
            "[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
                    + "([.][A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*");

    @Id
    @Setter(AccessLevel.NONE)
    private Short id = SINGLETON_ID;

    @Column(name = "logo_document_id")
    private UUID logoDocumentId;

    @Column(name = "favicon_document_id")
    private UUID faviconDocumentId;

    @Column(name = "banner_document_id")
    private UUID bannerDocumentId;

    /** قالب {@code #RRGGBB}؛ در DDL با CHECK کنترل می‌شود. */
    @Column(name = "primary_color", length = 7)
    private String primaryColor;

    @Column(name = "secondary_color", length = 7)
    private String secondaryColor;

    @Column(name = "accent_color", length = 7)
    private String accentColor;

    @Column(name = "contact_phone", length = 24)
    private String contactPhone;

    @Column(name = "contact_email", length = 320)
    private String contactEmail;

    @Column(name = "contact_address", columnDefinition = "TEXT")
    private String contactAddress;

    @Column(name = "whatsapp_url", columnDefinition = "TEXT")
    private String whatsappUrl;

    @Column(name = "telegram_url", columnDefinition = "TEXT")
    private String telegramUrl;

    @Column(name = "instagram_url", columnDefinition = "TEXT")
    private String instagramUrl;

    @Column(name = "contact_email_enabled", nullable = false)
    private boolean contactEmailEnabled;

    /** فقط هنگام فعال بودن اعلان ایمیلی الزامی است. */
    @Column(name = "contact_recipient_email", length = 320)
    private String contactRecipientEmail;

    @Column(name = "updated_at", nullable = false)
    @Setter(AccessLevel.NONE)
    private Instant updatedAt;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @PrePersist
    @PreUpdate
    void touch() {
        if (contactEmailEnabled && (contactRecipientEmail == null
                || contactRecipientEmail.length() > 320
                || !EMAIL_ADDRESS.matcher(contactRecipientEmail).matches())) {
            throw new IllegalArgumentException("A valid recipient email is required when notifications are enabled.");
        }
        this.updatedAt = Instant.now();
    }
}
