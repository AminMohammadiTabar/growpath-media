package com.growthpath.dto.request;

import com.growthpath.domain.entity.Content.ContentStatus;

import java.util.UUID;

/** Video editor fields. DMS names and scope always come from verified metadata. */
public record VideoEditRequest(long id, String title, long category, String summary, String body,
                               UUID videoKey, UUID coverKey, int duration, ContentStatus status) {}
