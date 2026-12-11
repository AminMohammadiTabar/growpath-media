package com.growthpath.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.core.io.ClassPathResource;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

/** Media catalogue, typed lookup and shared MVC view regression tests. */
class AdminMediaControllerTest {
    @Test
    void libraryAndVideoPickerShareTheSameMetadata() {
        // Both views must resolve the same stable identifiers, not duplicate file metadata.
        var media = new ExtendedModelMap();
        var video = new ExtendedModelMap();
        assertThat(new AdminMediaController().list(media)).isEqualTo("admin/media/list");
        new AdminVideosController().create(new MockHttpSession(), video);
        assertThat(media.get("library")).isEqualTo(video.get("library"));
        assertThat(media.get("mediaActive")).isEqualTo(true);
    }

    @Test
    void bundledFileSizesMatchAndIdentifiersAreUnique() throws Exception {
        // Verify actual classpath resources rather than trusting illustrative design numbers.
        List<Map<String,Object>> rows = DemoMediaCatalog.view();
        assertThat(rows).hasSize(6);
        assertThat(rows.stream().map(row -> row.get("key")).distinct()).hasSize(6);
        for (var row : rows) {
            var resource = new ClassPathResource("static" + row.get("url"));
            assertThat(resource.contentLength()).isEqualTo((Long) row.get("bytes"));
        }
    }

    @Test
    void unknownPathsAndWrongTypesCannotResolve() {
        // Only allowlisted identifiers of the requested type may resolve a file URL.
        assertThat(DemoMediaCatalog.find("../secret", true)).isNull();
        assertThat(DemoMediaCatalog.find("kids-cover", true)).isNull();
        assertThat(DemoMediaCatalog.find(null, false)).isNull();
        assertThat(DemoMediaCatalog.find("kids-video", true).seconds()).isEqualTo(3);
    }
}
