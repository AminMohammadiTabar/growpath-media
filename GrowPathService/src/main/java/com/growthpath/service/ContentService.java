package com.growthpath.service;

import com.growthpath.dto.request.ArticleSearchRequest;

import com.growthpath.dto.response.ArticleCard;
import com.growthpath.dto.response.ArticleCategory;
import com.growthpath.dto.response.ArticleListing;
import com.growthpath.dto.response.HomeHighlights;

import com.growthpath.domain.entity.Content;
import com.growthpath.domain.entity.Content.ContentStatus;
import com.growthpath.domain.entity.Content.ContentType;
import com.growthpath.repository.ContentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Reads summaries of published content for public pages. */
@Service
@RequiredArgsConstructor
@Slf4j
public class ContentService {
    private static final List<ContentType> ARTICLE_TYPES = List.of(ContentType.ARTICLE, ContentType.NEWS);
    private static final int PAGE_SIZE = 6;
    public static final int MAX_ARTICLE_QUERY_LENGTH = 120;

    private final ContentRepository contents;

    /** Loads a stable page of public articles and news, with category choices independent of the search. */
    @Transactional(readOnly = true)
    public ArticleListing getPublishedArticles(ArticleSearchRequest request) {
        String query = request.query();
        Long categoryId = request.categoryId();
        String term = query == null ? "" : query.strip();
        term = term.substring(0, Math.min(term.length(), MAX_ARTICLE_QUERY_LENGTH));
        // JPA offsets are integers. Keep even a manually entered page within their range.
        int index = Math.clamp(request.pageNumber(), 1, Integer.MAX_VALUE / PAGE_SIZE) - 1;
        Sort sort = Sort.by(Sort.Direction.DESC, "publishedAt", "id");
        Page<Content> results = contents.searchPublishedArticles(ARTICLE_TYPES, ContentStatus.PUBLISHED,
                categoryId, term, PageRequest.of(index, PAGE_SIZE, sort));
        if (results.getTotalPages() > 0 && index >= results.getTotalPages()) {
            index = results.getTotalPages() - 1;
            results = contents.searchPublishedArticles(ARTICLE_TYPES, ContentStatus.PUBLISHED,
                    categoryId, term, PageRequest.of(index, PAGE_SIZE, sort));
        }
        var categories = contents.findPublishedCategories(ARTICLE_TYPES, ContentStatus.PUBLISHED).stream()
                .map(category -> new ArticleCategory(category.getId(), category.getName()))
                .toList();
        var cards = results.stream().map(item -> new ArticleCard(item.getId(), item.getTitle(),
                item.getCategory().getName(), item.getSummary(), item.getBody(),
                item.getContentType() == ContentType.NEWS)).toList();
        log.debug("Loaded public articles: page={}, results={}, categoryFiltered={}, searched={}",
                index + 1, results.getTotalElements(), categoryId != null, !term.isEmpty());
        return new ArticleListing(cards, categories, term, index + 1,
                results.getTotalElements(), !results.isEmpty() && results.hasPrevious(), results.hasNext());
    }




    /** Picks the latest published article or news item and video for the existing home cards. */
    @Transactional(readOnly = true)
    public HomeHighlights getHomeHighlights() {
        String articleTitle = contents
                .findFirstByContentTypeInAndStatusOrderByPublishedAtDescIdDesc(
                        List.of(ContentType.ARTICLE, ContentType.NEWS), ContentStatus.PUBLISHED)
                .map(Content::getTitle).orElse(null);
        String videoTitle = contents
                .findFirstByContentTypeInAndStatusOrderByPublishedAtDescIdDesc(
                        List.of(ContentType.VIDEO), ContentStatus.PUBLISHED)
                .map(Content::getTitle).orElse(null);
        log.debug("Loaded home highlights: articleOrNews={}, video={}",
                articleTitle != null, videoTitle != null);
        return new HomeHighlights(articleTitle, videoTitle);
    }
}
