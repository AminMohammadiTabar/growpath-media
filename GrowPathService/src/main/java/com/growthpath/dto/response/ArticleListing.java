package com.growthpath.dto.response;

import java.util.List;

/** Results and pagination metadata consumed by the MVC view. */
public record ArticleListing(List<ArticleCard> cards, List<ArticleCategory> categories, String query,
                                 int page, long total, boolean previous, boolean next) {}
