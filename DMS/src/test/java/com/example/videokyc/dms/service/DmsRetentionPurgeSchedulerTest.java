package com.example.videokyc.dms.service;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit test verifying {@link DmsRetentionPurgeScheduler} cutoff calculation and batch delegation. */
class DmsRetentionPurgeSchedulerTest {

    @Test
    void purgeExpiredDelegatesWithExpectedRetentionCutoffAndBatchSize() {
        DmsFileService fileService = Mockito.mock(DmsFileService.class);
        DmsRetentionProperties properties = new DmsRetentionProperties();
        properties.setEnabled(true);
        properties.setDeletedAfter(Duration.ofDays(15));
        properties.setBatchSize(25);

        Instant now = Instant.parse("2026-12-01T12:00:00Z");
        Clock fixedClock = Clock.fixed(now, ZoneOffset.UTC);
        Instant expectedCutoff = now.minus(Duration.ofDays(15));

        when(fileService.purgeExpiredDeletedFiles(expectedCutoff, 25)).thenReturn(3);

        var scheduler = new DmsRetentionPurgeScheduler(fileService, properties, fixedClock);
        scheduler.purgeExpired();

        verify(fileService).purgeExpiredDeletedFiles(expectedCutoff, 25);
    }
}
