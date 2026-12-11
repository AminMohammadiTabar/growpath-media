package com.growthpath.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import static org.assertj.core.api.Assertions.assertThat;

/** Verifies view selection and the flags required by the shared Mustache layout. */
class AdminUsersControllerTest {
    @Test
    void rendersUserManagementWithoutRealAccountData() {
        var model = new ExtendedModelMap();
        assertThat(new AdminUsersController().list(model)).isEqualTo("admin/users/list");
        assertThat(model.get("usersActive")).isEqualTo(true);
        assertThat(model.get("usersPage")).isEqualTo(true);
        assertThat(model.containsAttribute("users")).isFalse();
    }
}
