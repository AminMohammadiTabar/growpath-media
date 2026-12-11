package com.growthpath.domain.entity;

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
public class SiteSettings {

    /** شناسه ثابت تنها ردیف تنظیمات. */
    public static final short SINGLETON_ID = 1;

    // Keep the address syntax aligned with the form's email input and the V2 database constraint.
    private static final Pattern EMAIL_ADDRESS = Pattern.compile(
            "[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
                    + "([.][A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*");

    @Id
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

    public Short getId() { return id; }
    public UUID getLogoDocumentId() { return logoDocumentId; }
    public void setLogoDocumentId(UUID logoDocumentId) { this.logoDocumentId = logoDocumentId; }
    public UUID getFaviconDocumentId() { return faviconDocumentId; }
    public void setFaviconDocumentId(UUID faviconDocumentId) { this.faviconDocumentId = faviconDocumentId; }
    public UUID getBannerDocumentId() { return bannerDocumentId; }
    public void setBannerDocumentId(UUID bannerDocumentId) { this.bannerDocumentId = bannerDocumentId; }
    public String getPrimaryColor() { return primaryColor; }
    public void setPrimaryColor(String primaryColor) { this.primaryColor = primaryColor; }
    public String getSecondaryColor() { return secondaryColor; }
    public void setSecondaryColor(String secondaryColor) { this.secondaryColor = secondaryColor; }
    public String getAccentColor() { return accentColor; }
    public void setAccentColor(String accentColor) { this.accentColor = accentColor; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
    public String getContactAddress() { return contactAddress; }
    public void setContactAddress(String contactAddress) { this.contactAddress = contactAddress; }
    public String getWhatsappUrl() { return whatsappUrl; }
    public void setWhatsappUrl(String whatsappUrl) { this.whatsappUrl = whatsappUrl; }
    public String getTelegramUrl() { return telegramUrl; }
    public void setTelegramUrl(String telegramUrl) { this.telegramUrl = telegramUrl; }
    public String getInstagramUrl() { return instagramUrl; }
    public void setInstagramUrl(String instagramUrl) { this.instagramUrl = instagramUrl; }
    public boolean isContactEmailEnabled() { return contactEmailEnabled; }
    public void setContactEmailEnabled(boolean contactEmailEnabled) { this.contactEmailEnabled = contactEmailEnabled; }
    public String getContactRecipientEmail() { return contactRecipientEmail; }
    public void setContactRecipientEmail(String contactRecipientEmail) { this.contactRecipientEmail = contactRecipientEmail; }
    public Instant getUpdatedAt() { return updatedAt; }
    public UUID getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(UUID updatedBy) { this.updatedBy = updatedBy; }
}
