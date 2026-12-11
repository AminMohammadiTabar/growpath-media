package com.growthpath.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import static org.assertj.core.api.Assertions.assertThat;

/** Verifies the moderation view and shared navigation flags. */
class AdminCommentsControllerTest {
    @Test
    void rendersModerationView() {
        var model = new ExtendedModelMap();
        assertThat(new AdminCommentsController().list(model)).isEqualTo("admin/comments/list");
        assertThat(model.get("commentsActive")).isEqualTo(true);
        assertThat(model.get("commentsPage")).isEqualTo(true);
    }
}
