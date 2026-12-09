package com.example.videokyc.dms.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

/**
 * Opt-in scheduled retention job that physically purges logically deleted DMS files
 * older than {@link DmsRetentionProperties#getDeletedAfter()} and recovers stale
 * {@code PURGE_PENDING} entries.
 */
@Component
@EnableScheduling
@EnableConfigurationProperties(DmsRetentionProperties.class)
@ConditionalOnProperty(name = "dms.retention.auto-purge.enabled", havingValue = "true")
public class DmsRetentionPurgeScheduler {
    private static final Logger log = LoggerFactory.getLogger(DmsRetentionPurgeScheduler.class);

    private final DmsFileService files;
    private final DmsRetentionProperties properties;
    private final Clock clock;

    public DmsRetentionPurgeScheduler(DmsFileService files, DmsRetentionProperties properties, Clock clock) {
        this.files = files;
        this.properties = properties;
        this.clock = clock;
    }

    /** Runs periodic retention purge using UTC clock and configured batch size. */
    @Scheduled(fixedDelayString = "${dms.retention.auto-purge.fixed-delay:1h}")
    public void purgeExpired() {
        Instant cutoff = clock.instant().minus(properties.getDeletedAfter());
        int purged = files.purgeExpiredDeletedFiles(cutoff, properties.getBatchSize());
        if (purged > 0) {
            log.atInfo().addKeyValue("event", "dms.retention.purge")
                    .addKeyValue("purgedCount", purged)
                    .log("Scheduled DMS retention purge completed");
        }
    }
}
