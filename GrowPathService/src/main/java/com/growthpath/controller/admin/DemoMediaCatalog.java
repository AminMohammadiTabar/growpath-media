package com.growthpath.controller.admin;

import java.util.List;
import java.util.Map;

/** Shared, immutable catalogue of bundled demonstration assets; not a file store or DMS client. */
final class DemoMediaCatalog {
    private DemoMediaCatalog() {}

    /** Byte sizes describe the actual bundled files; no user-controlled path is resolved. */
    private static final List<Asset> LIBRARY = List.of(
            new Asset("kids-video", "kids-demo.mp4", "/videos/demo/kids.mp4", "/images/hero-kids.webp", true, 3, 38410L),
            new Asset("study-video", "study-demo.mp4", "/videos/demo/study.mp4", "/images/students-study.webp", true, 3, 47926L),
            new Asset("family-video", "family-demo.mp4", "/videos/demo/family.mp4", "/images/family-counseling.webp", true, 3, 46857L),
            new Asset("kids-cover", "hero-kids.webp", "/images/hero-kids.webp", "/images/hero-kids.webp", false, 0, 184154L),
            new Asset("study-cover", "students-study.webp", "/images/students-study.webp", "/images/students-study.webp", false, 0, 251966L),
            new Asset("family-cover", "family-counseling.webp", "/images/family-counseling.webp", "/images/family-counseling.webp", false, 0, 221862L));

    /** Select only a known identifier of the requested type, preventing arbitrary URL injection. */
    static Asset find(String key, boolean video) {
        return LIBRARY.stream().filter(a -> a.key().equals(key) && a.video() == video).findFirst().orElse(null);
    }

    /** Both the picker and library render the same immutable metadata. */
    static List<Map<String,Object>> view() {
        return LIBRARY.stream().map(a -> Map.<String,Object>of(
                "key", a.key(), "name", a.name(), "url", a.url(), "thumb", a.thumb(),
                "kind", a.video() ? "video" : "image", "seconds", a.seconds(),
                "kindLabel", a.video() ? "ویدئوی آزمایشی" : "تصویر", "bytes", a.bytes())).toList();
    }

    record Asset(String key, String name, String url, String thumb, boolean video, int seconds, long bytes) {}
}
