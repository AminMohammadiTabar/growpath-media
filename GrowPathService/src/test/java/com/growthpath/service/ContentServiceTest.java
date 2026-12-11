package com.growthpath.service;

import com.growthpath.domain.entity.Content;
import com.growthpath.domain.entity.Content.ContentStatus;
import com.growthpath.domain.entity.Content.ContentType;
import com.growthpath.domain.repository.ContentRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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

        assertThat(service.getHomeHighlights()).isEqualTo(new ContentService.HomeHighlights("Latest news", "Latest video"));
    }

    @Test
    void returnsAbsentTitlesWhenThePublishedCatalogueIsEmpty() {
        assertThat(service.getHomeHighlights()).isEqualTo(new ContentService.HomeHighlights(null, null));
    }
}
