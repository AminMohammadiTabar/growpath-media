package com.example.videokyc.dms.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Retention and scheduled auto-purge settings for DMS.
 * <p>
 * Auto-purge is disabled by default ({@code dms.retention.auto-purge.enabled=false}) so logically
 * deleted files are only physically purged after an explicit operator opt-in.
 */
@ConfigurationProperties(prefix = "dms.retention.auto-purge")
public class DmsRetentionProperties {
    private boolean enabled = false;
    private Duration deletedAfter = Duration.ofDays(30);
    private Duration fixedDelay = Duration.ofHours(1);
    private int batchSize = 50;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Duration getDeletedAfter() {
        return deletedAfter;
    }

    public void setDeletedAfter(Duration deletedAfter) {
        this.deletedAfter = deletedAfter;
    }

    public Duration getFixedDelay() {
        return fixedDelay;
    }

    public void setFixedDelay(Duration fixedDelay) {
        this.fixedDelay = fixedDelay;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }
}
