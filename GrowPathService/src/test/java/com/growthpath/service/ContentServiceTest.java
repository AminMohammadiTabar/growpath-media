package com.growthpath.service;

import com.growthpath.dto.request.ArticleSearchRequest;

import com.growthpath.dto.response.HomeHighlights;

import com.growthpath.domain.entity.Content;
import com.growthpath.domain.entity.Content.ContentStatus;
import com.growthpath.domain.entity.Content.ContentType;
import com.growthpath.repository.ContentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;


import static org.assertj.core.api.Assertions.assertThat;

import static org.mockito.Mockito.mock;

import static org.mockito.Mockito.when;

import static org.mockito.Mockito.verify;

class ContentServiceTest {
    private final ContentRepository repository = mock(ContentRepository.class);
    private final ContentService service = new ContentService(repository);

    @Test
    void returnsTitlesFromPublishedContentInEachHomeGroup() {
        Content news = new Content();
        news.setTitle("Latest news");
        Content video = new Content();
        video.setTitle("Latest video");
        when(repository.findFirstByContentTypeInAndStatusOrderByPublishedAtDescIdDesc(
                List.of(ContentType.ARTICLE, ContentType.NEWS), ContentStatus.PUBLISHED)).thenReturn(Optional.of(news));
        when(repository.findFirstByContentTypeInAndStatusOrderByPublishedAtDescIdDesc(
                List.of(ContentType.VIDEO), ContentStatus.PUBLISHED)).thenReturn(Optional.of(video));

        assertThat(service.getHomeHighlights()).isEqualTo(new HomeHighlights("Latest news", "Latest video"));
    }

    @Test
    void searchesOnlyPublishedMagazineTypesAndNormalizesPageAndQuery() {
        var types = List.of(ContentType.ARTICLE, ContentType.NEWS);
        var page = PageRequest.of(0, 6, Sort.by(Sort.Direction.DESC, "publishedAt", "id"));
        when(repository.searchPublishedArticles(types, ContentStatus.PUBLISHED, 9L, "title", page))
                .thenReturn(Page.empty(page));

        var listing = service.getPublishedArticles(new ArticleSearchRequest(" title ", 9L, -1));

        assertThat(listing.query()).isEqualTo("title");
        assertThat(listing.page()).isEqualTo(1);
        assertThat(listing.cards()).isEmpty();
        assertThat(listing.next()).isFalse();
        verify(repository).findPublishedCategories(types, ContentStatus.PUBLISHED);
    }

    @Test
    void returnsAbsentTitlesWhenThePublishedCatalogueIsEmpty() {
        assertThat(service.getHomeHighlights()).isEqualTo(new HomeHighlights(null, null));
    }
}
