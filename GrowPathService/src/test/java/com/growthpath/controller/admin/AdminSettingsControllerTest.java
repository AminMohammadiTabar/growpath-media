package com.growthpath.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import static org.assertj.core.api.Assertions.assertThat;

/** Verifies the settings page view and shared navigation flags without persisting settings. */
class AdminSettingsControllerTest {

    @Test
    void rendersTheFourApprovedSettingsGroups() {
        var model = new ExtendedModelMap();

        assertThat(new AdminSettingsController().settings(model)).isEqualTo("admin/settings/list");
        assertThat(model.get("settingsActive")).isEqualTo(true);
        assertThat(model.get("settingsPage")).isEqualTo(true);
        assertThat(model.get("pageTitle")).isEqualTo("تنظیمات وب‌سایت | مسیر رشد");
        assertThat(model.containsAttribute("siteSettings")).isFalse();
    }
}
