package com.growthpath.dto.response;

/** Public display data for each card, without links to unpublished resources. */
public record ArticleCard(Long id, String title, String category, String summary, String body, boolean news) {}
