package com.growthpath.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import static org.assertj.core.api.Assertions.assertThat;

/** Tests inbox view selection and the flags required by the shared Mustache layout. */
class AdminContactsControllerTest {
    @Test
    void rendersContactInboxWithActiveNavigation() {
        var model = new ExtendedModelMap();
        var view = new AdminContactsController().list(model);
        assertThat(view).isEqualTo("admin/contacts/list");
        assertThat(model.get("contactsActive")).isEqualTo(true);
        assertThat(model.get("contactsPage")).isEqualTo(true);
        assertThat(model.containsAttribute("messages")).isFalse(); // No real records in the server model.
    }
}
