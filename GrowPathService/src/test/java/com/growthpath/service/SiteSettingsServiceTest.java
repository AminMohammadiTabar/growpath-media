package com.growthpath.service;

import com.growthpath.domain.entity.SiteSettings;
import com.growthpath.domain.repository.SiteSettingsRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SiteSettingsServiceTest {
    private final SiteSettingsRepository repository = mock(SiteSettingsRepository.class);
    private final SiteSettingsService service = new SiteSettingsService(repository);

    @Test
    void returnsConfiguredPublicFieldsAndApprovedHttpsLinks() {
        SiteSettings site = new SiteSettings();
        site.setContactPhone(" 02112345678 ");
        site.setContactEmail("info@example.invalid");
        site.setContactAddress("تهران");
        site.setWhatsappUrl("https://wa.me/123");
        site.setTelegramUrl("https://t.me/growthpath");
        site.setInstagramUrl("https://www.instagram.com/growthpath");
        site.setContactRecipientEmail("private@example.invalid");
        when(repository.findById(SiteSettings.SINGLETON_ID)).thenReturn(Optional.of(site));

        assertThat(service.getPublicSettings()).isEqualTo(new SiteSettingsService.PublicSiteSettings("02112345678",
                "info@example.invalid", "تهران", "https://wa.me/123", "https://t.me/growthpath",
                "https://www.instagram.com/growthpath"));
    }

    @Test
    void leavesInvalidOrUnconfiguredSocialLinksAbsent() {
        SiteSettings site = new SiteSettings();
        site.setWhatsappUrl("http://wa.me/123");
        site.setTelegramUrl("https://t.me.example.invalid/");
        site.setInstagramUrl("https://not a valid uri");
        when(repository.findById(SiteSettings.SINGLETON_ID)).thenReturn(Optional.of(site));

        assertThat(service.getPublicSettings())
                .isEqualTo(new SiteSettingsService.PublicSiteSettings(null, null, null, null, null, null));
    }

    @Test
    void returnsAbsentSettingsWhenTheSingletonRowIsMissing() {
        assertThat(service.getPublicSettings())
                .isEqualTo(new SiteSettingsService.PublicSiteSettings(null, null, null, null, null, null));
    }
}
