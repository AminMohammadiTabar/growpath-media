package com.growthpath.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for the session-scoped Hybrid article prototype. No database or external API is mocked. */
class AdminArticlesControllerTest {
    private final AdminArticlesController controller = new AdminArticlesController();
    private final MockHttpSession session = new MockHttpSession();

    /** Read the view model through the public controller contract. */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> rows(MockHttpSession current) {
        var model = new ExtendedModelMap();
        assertEquals("admin/articles/list", controller.list(current, model));
        return (List<Map<String, Object>>) model.get("articleRows");
    }

    /** Submit a valid sample editor form with a caller-selected publication status. */
    private String save(long id, String title, String status, ExtendedModelMap model) {
        return controller.save(id, title, "ARTICLE", "فرزندپروری", "خلاصه", "متن نمونه", "",
                "", "", status, session, model, new RedirectAttributesModelMap());
    }

    @Test
    void createEditAndPreviewShareTheCorrectRecord() {
        // Create opens the same editor with ID zero, while edit/preview resolve real IDs.
        var model = new ExtendedModelMap();
        assertEquals("admin/articles/editor", controller.create(session, model));
        assertEquals(0L, ((Map<?, ?>) model.get("item")).get("id"));
        model.clear();
        assertEquals("admin/articles/editor", controller.edit(1L, session, model));
        var title = ((Map<?, ?>) model.get("item")).get("title");
        model.clear();
        assertEquals("admin/articles/preview", controller.preview(1L, session, model));
        assertEquals(title, ((Map<?, ?>) model.get("item")).get("title"));
    }

    @Test
    void validDraftCanBeCreatedEditedAndPublished() {
        // Arrange and act: save a new draft then publish the same ID.
        assertEquals(12, rows(session).size());
        assertEquals("redirect:/admin/articles", save(0, "مقاله جدید", "DRAFT", new ExtendedModelMap()));
        var draft = rows(session).getFirst();
        assertEquals("DRAFT", draft.get("status"));
        assertEquals("—", draft.get("date"));
        long id = (Long) draft.get("id");
        assertEquals("redirect:/admin/articles", save(id, "عنوان ویرایش شده", "PUBLISHED", new ExtendedModelMap()));
        // Assert that editing does not create a duplicate and sets the first publication date.
        var published = rows(session).getFirst();
        assertEquals(13, rows(session).size());
        assertEquals(id, published.get("id"));
        assertEquals("عنوان ویرایش شده", published.get("title"));
        assertEquals("PUBLISHED", published.get("status"));
        assertNotEquals("—", published.get("date"));
    }

    @Test
    void invalidInputReturnsEditorWithoutMutation() {
        var model = new ExtendedModelMap();
        assertEquals("admin/articles/editor", save(0, "  ", "DRAFT", model));
        assertNotNull(model.get("error"));
        assertEquals(12, rows(session).size());
        assertEquals("admin/articles/editor", save(0, "عنوان", "INVALID", new ExtendedModelMap()));
        assertEquals(12, rows(session).size());
    }

    @Test
    void confirmedArchiveStatusAndDeleteActionsUpdateOnlyTheSelectedRecord() {
        var redirect = new RedirectAttributesModelMap();
        assertEquals("redirect:/admin/articles", controller.action(1, "archive", "", session, redirect));
        assertEquals("ARCHIVED", rows(session).getFirst().get("status"));
        controller.action(1, "status", "PUBLISHED", session, redirect);
        assertEquals("PUBLISHED", rows(session).getFirst().get("status"));
        controller.action(1, "delete", "", session, redirect);
        assertEquals(11, rows(session).size());
        assertTrue(rows(session).stream().noneMatch(row -> row.get("id").equals(1L)));
    }

    @Test
    void unknownIdAndInvalidActionAreRejected() {
        var model = new ExtendedModelMap();
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.edit(999, session, model)).getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.preview(999, session, model)).getStatusCode().value());
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> controller.action(1, "invalid", "", session, new RedirectAttributesModelMap())).getStatusCode().value());
    }

    @Test
    void categoriesAreUniqueAndSessionStateIsIsolated() {
        // Create the same category twice; the second request must not duplicate it.
        var redirect = new RedirectAttributesModelMap();
        controller.category("دسته جدید", session, redirect);
        controller.category("دسته جدید", session, redirect);
        controller.category(" ", session, redirect);
        var model = new ExtendedModelMap();
        controller.list(session, model);
        assertEquals(6, ((List<?>) model.get("categories")).size());
        save(0, "فقط نشست اول", "DRAFT", new ExtendedModelMap());
        assertEquals(13, rows(session).size());
        assertEquals(12, rows(new MockHttpSession()).size());
    }
}
