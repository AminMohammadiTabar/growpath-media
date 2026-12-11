package com.growthpath.controller.admin;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import static org.junit.jupiter.api.Assertions.*;

/** Unit coverage of Hybrid video metadata, typed media selection and session isolation. */
class AdminVideosControllerTest {
    private final AdminVideosController controller = new AdminVideosController();
    private final MockHttpSession session = new MockHttpSession();

    /** Access the controller's actual list model through its public interface. */
    @SuppressWarnings("unchecked")
    private List<Map<String,Object>> rows(MockHttpSession current) {
        var model = new ExtendedModelMap();
        assertEquals("admin/videos/list",controller.list(current,model));
        return (List<Map<String,Object>>) model.get("videoRows");
    }

    /** Submit a representative form with caller-selected media and publication status. */
    private String save(long id,String title,String videoKey,String videoName,String coverKey,String status,ExtendedModelMap model) {
        return controller.save(id,title,"فرزندپروری","خلاصه","متن",videoKey,videoName,coverKey,"",0,status,session,model,new RedirectAttributesModelMap());
    }

    @Test
    void createEditAndPreviewResolveCorrectRecord() {
        var model=new ExtendedModelMap();
        assertEquals("admin/videos/editor",controller.create(session,model));
        assertEquals(0L,((Map<?,?>)model.get("item")).get("id"));
        assertEquals(6,((List<?>)model.get("library")).size());
        model.clear();
        assertEquals("admin/videos/editor",controller.edit(1,session,model));
        var title=((Map<?,?>)model.get("item")).get("title");
        model.clear();
        assertEquals("admin/videos/preview",controller.preview(1,session,model));
        assertEquals(title,((Map<?,?>)model.get("item")).get("title"));
    }

    @Test
    void draftThenPublishPreservesIdentityAndDerivesLibraryMetadata() {
        // Save an incomplete draft, then select an actual demo asset and publish the same ID.
        assertEquals("redirect:/admin/videos",save(0,"ویدئوی جدید","","","","DRAFT",new ExtendedModelMap()));
        var draft=rows(session).getFirst();
        assertEquals("—",draft.get("date"));
        long id=(Long)draft.get("id");
        assertEquals("redirect:/admin/videos",save(id,"ویرایش","study-video","untrusted.mp4","study-cover","PUBLISHED",new ExtendedModelMap()));
        var item=rows(session).getFirst();
        assertEquals(9,rows(session).size());
        assertEquals(id,item.get("id")); assertEquals(3,item.get("duration"));
        assertEquals("study-demo.mp4",item.get("videoName"));
        assertEquals("/videos/demo/study.mp4",item.get("videoUrl"));
        assertNotEquals("—",item.get("date"));
    }

    @Test
    void invalidTitleMissingVideoAndWrongMediaTypeAreRejected() {
        for (String[] form:List.of(new String[]{" ","kids-video","PUBLISHED"},new String[]{"عنوان","","PUBLISHED"},
                new String[]{"عنوان","kids-cover","DRAFT"},new String[]{"عنوان","unknown","DRAFT"},new String[]{"عنوان","kids-video","BAD"})) {
            var model=new ExtendedModelMap();
            assertEquals("admin/videos/editor",save(0,form[0],form[1],"","",form[2],model));
            assertNotNull(model.get("error"));
        }
        assertEquals(8,rows(session).size());
    }

    @Test
    void localFilenameIsMetadataAndCannotResolveAnArbitraryUrl() {
        assertEquals("redirect:/admin/videos",save(0,"محلی","","local.mp4","","PUBLISHED",new ExtendedModelMap()));
        assertEquals("",rows(session).getFirst().get("videoUrl"));
        assertEquals("admin/videos/editor",save(0,"مسیر","","../secret.mp4","","DRAFT",new ExtendedModelMap()));
        assertEquals("admin/videos/editor",save(0,"نوع","","file.exe","","DRAFT",new ExtendedModelMap()));
        assertEquals("admin/videos/editor",save(0,"کاور","kids-video","","study-video","DRAFT",new ExtendedModelMap()));
        assertEquals(9,rows(session).size());
    }

    @Test
    void shortActionsPreserveEngagementAndRejectUnknownOperations() {
        var redirect=new RedirectAttributesModelMap();
        controller.action(1,"archive","",session,redirect);
        assertEquals("ARCHIVED",rows(session).getFirst().get("status"));
        controller.action(1,"status","PUBLISHED",session,redirect);
        assertEquals(432,rows(session).getFirst().get("likes"));
        assertEquals("2026-11-27",rows(session).getFirst().get("date"));
        assertEquals(400,assertThrows(ResponseStatusException.class,()->controller.action(1,"bad","",session,redirect)).getStatusCode().value());
        controller.action(1,"delete","",session,redirect);
        assertEquals(7,rows(session).size());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->controller.preview(1,session,new ExtendedModelMap())).getStatusCode().value());
    }

    @Test
    void categoriesAndContentStayIsolatedBySession() {
        var redirect=new RedirectAttributesModelMap();
        controller.category("دسته جدید",session,redirect); controller.category("دسته جدید",session,redirect); controller.category(" ",session,redirect);
        var model=new ExtendedModelMap();controller.list(session,model);
        assertEquals(5,((List<?>)model.get("categories")).size());
        save(0,"فقط نشست اول","","","","DRAFT",new ExtendedModelMap());
        assertEquals(9,rows(session).size()); assertEquals(8,rows(new MockHttpSession()).size());
    }

    @Test
    void statusActionCannotPublishAnEmptyDraft() {
        save(0,"پیش‌نویس بدون فایل","","","","DRAFT",new ExtendedModelMap());
        long id=(Long)rows(session).getFirst().get("id");
        controller.action(id,"status","PUBLISHED",session,new RedirectAttributesModelMap());
        assertEquals("DRAFT",rows(session).getFirst().get("status"));
    }
}
