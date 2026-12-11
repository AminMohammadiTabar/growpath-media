package com.growthpath.service;

import com.growthpath.domain.entity.SiteSettings;
import com.growthpath.domain.repository.SiteSettingsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** Provides the public subset of the site settings for display. */
@Service
public class SiteSettingsService {
    private static final Logger log = LoggerFactory.getLogger(SiteSettingsService.class);
    private final SiteSettingsRepository settings;

    public SiteSettingsService(SiteSettingsRepository settings) {
        this.settings = settings;
    }

    /** Returns public contact details and safe social links, defaulting to absent values when unconfigured. */
    @Transactional(readOnly = true)
    public PublicSiteSettings getPublicSettings() {
        Optional<SiteSettings> row = settings.findById(SiteSettings.SINGLETON_ID);
        log.debug("Loaded public site settings: configuredRowPresent={}", row.isPresent());
        SiteSettings site = row.orElseGet(SiteSettings::new);
        return new PublicSiteSettings(text(site.getContactPhone()), text(site.getContactEmail()),
                text(site.getContactAddress()),
                socialUrl(site.getWhatsappUrl(), Set.of("wa.me", "whatsapp.com", "www.whatsapp.com")),
                socialUrl(site.getTelegramUrl(), Set.of("t.me", "telegram.me")),
                socialUrl(site.getInstagramUrl(), Set.of("instagram.com", "www.instagram.com")));
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    // The URL reaches an href, so validate at the public read boundary as well as at future writes.
    private static String socialUrl(String value, Set<String> allowedHosts) {
        String candidate = text(value);
        if (candidate == null) {
            return null;
        }
        try {
            URI uri = URI.create(candidate);
            if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getRawUserInfo() == null
                    && allowedHosts.contains(uri.getHost().toLowerCase(Locale.ROOT))) {
                return uri.toASCIIString();
            }
        } catch (IllegalArgumentException ignored) {
            // A malformed stored URL should render the existing disabled control.
        }
        return null;
    }

    /** Public display values only. Notification settings and DMS references stay server-side. */
    public record PublicSiteSettings(String phone, String email, String address,
                                     String whatsappUrl, String telegramUrl, String instagramUrl) {}
}
