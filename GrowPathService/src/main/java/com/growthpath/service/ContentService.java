package com.growthpath.service;

import com.growthpath.domain.entity.Content;
import com.growthpath.domain.entity.Content.ContentStatus;
import com.growthpath.domain.entity.Content.ContentType;
import com.growthpath.domain.repository.ContentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Reads summaries of published content for public pages. */
@Service
public class ContentService {
    private static final Logger log = LoggerFactory.getLogger(ContentService.class);
    private final ContentRepository contents;

    public ContentService(ContentRepository contents) {
        this.contents = contents;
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

    /** Titles only, so the public page cannot expose an internal entity or an unpublished body. */
    public record HomeHighlights(String articleTitle, String videoTitle) {}
}
