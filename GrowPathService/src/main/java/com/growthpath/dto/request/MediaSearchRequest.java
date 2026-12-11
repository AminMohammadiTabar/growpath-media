package com.growthpath.dto.request;

/** Optional category and one-based page number for the public video gallery. */
public record MediaSearchRequest(Long categoryId, int pageNumber) {
}
