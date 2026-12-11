package com.growthpath.dto.request;

/** Filters supplied to the public magazine listing. */
public record ArticleSearchRequest(String query, Long categoryId, int pageNumber) {}
