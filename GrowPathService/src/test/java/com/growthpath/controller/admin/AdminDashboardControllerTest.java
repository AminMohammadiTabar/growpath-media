package com.growthpath.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for the dashboard's fixed, illustrative view model. */
class AdminDashboardControllerTest {
    private final AdminDashboardController controller = new AdminDashboardController();

    @Test
    void adminEntryRedirectsToDashboard() {
        assertEquals("redirect:/admin/dashboard", controller.admin());
    }

    @Test
    void dashboardContainsTheApprovedSections() {
        // The dashboard currently displays samples, not live analytics.
        var model = new ExtendedModelMap();
        assertEquals("admin/dashboard", controller.dashboard(model));
        assertEquals(true, model.get("dashboardActive"));
        assertEquals(4, ((List<?>) model.get("metrics")).size());
        assertEquals(3, ((List<?>) model.get("commentStatuses")).size());
        for (String section : List.of("activities", "messages", "comments")) {
            assertFalse(((List<?>) model.get(section)).isEmpty(), section);
        }
        assertFalse(model.containsAttribute("requests"));
    }

    /** The illustrative chart and card must agree on their comment count. */
    @Test
    void commentStatusesSumToDisplayedTotal() {
        var model = new ExtendedModelMap();
        controller.dashboard(model);
        var statuses = (List<?>) model.get("commentStatuses");
        int total = statuses.stream().map(java.util.Map.class::cast)
                .mapToInt(row -> Integer.parseInt(row.get("count").toString())).sum();
        assertEquals(Integer.parseInt(model.get("commentTotal").toString()), total);
    }
}
