package com.growthpath.dto.response;

/** Titles only, so the public page cannot expose an internal entity or an unpublished body. */
public record HomeHighlights(String articleTitle, String videoTitle) {}
