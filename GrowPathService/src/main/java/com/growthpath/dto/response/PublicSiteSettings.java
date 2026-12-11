package com.growthpath.dto.response;

/** Public display values only. Notification settings and DMS references stay server-side. */
public record PublicSiteSettings(String phone, String email, String address,
                                     String whatsappUrl, String telegramUrl, String instagramUrl) {}
