package com.example.videokyc.dms.storage;

/**
 * Supported binary media formats recognized via magic bytes in {@link FileSignaturePolicy}.
 * <p>
 * Default DMS policy permits {@code PDF}, {@code PNG}, {@code JPEG}, {@code MP4}, and {@code WEBM}.
 * Additional formats can be opted into explicitly via {@code dms.storage.allowed-formats}.
 */
public enum MediaFormat {
    PDF("application/pdf", "pdf"),
    PNG("image/png", "png"),
    JPEG("image/jpeg", "jpg"),
    MP4("video/mp4", "mp4"),
    WEBM("video/webm", "webm"),
    GIF("image/gif", "gif"),
    WEBP("image/webp", "webp"),
    WAV("audio/wav", "wav");

    private final String contentType;
    private final String extension;

    MediaFormat(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    public String contentType() {
        return contentType;
    }

    public String extension() {
        return extension;
    }
}
