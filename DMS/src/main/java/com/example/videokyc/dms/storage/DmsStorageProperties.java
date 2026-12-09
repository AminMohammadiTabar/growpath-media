package com.example.videokyc.dms.storage;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

import java.util.EnumSet;
import java.util.Set;

/**
 * Storage and upload validation settings for DMS.
 * <p>
 * Defaults preserve the baseline 50 MB size ceiling and the five approved media formats
 * ({@code PDF}, {@code PNG}, {@code JPEG}, {@code MP4}, {@code WEBM}).
 */
@ConfigurationProperties(prefix = "dms.storage")
public class DmsStorageProperties {
    private String root = "./storage/dms";
    private DataSize maxFileSize = DataSize.ofMegabytes(50);
    private Set<MediaFormat> allowedFormats = EnumSet.of(
            MediaFormat.PDF,
            MediaFormat.PNG,
            MediaFormat.JPEG,
            MediaFormat.MP4,
            MediaFormat.WEBM
    );

    @PostConstruct
    void validate() {
        if (root == null || root.isBlank()) {
            throw new IllegalStateException("dms.storage.root must not be blank");
        }
        if (maxFileSize == null || maxFileSize.toBytes() <= 0) {
            throw new IllegalStateException("dms.storage.max-file-size must be positive");
        }
        if (allowedFormats == null || allowedFormats.isEmpty()) {
            throw new IllegalStateException("dms.storage.allowed-formats must include at least one format");
        }
    }

    public String getRoot() {
        return root;
    }

    public void setRoot(String root) {
        this.root = root;
    }

    public DataSize getMaxFileSize() {
        return maxFileSize;
    }

    public void setMaxFileSize(DataSize maxFileSize) {
        this.maxFileSize = maxFileSize;
    }

    public Set<MediaFormat> getAllowedFormats() {
        return allowedFormats;
    }

    public void setAllowedFormats(Set<MediaFormat> allowedFormats) {
        this.allowedFormats = allowedFormats != null ? allowedFormats : EnumSet.noneOf(MediaFormat.class);
    }
}
