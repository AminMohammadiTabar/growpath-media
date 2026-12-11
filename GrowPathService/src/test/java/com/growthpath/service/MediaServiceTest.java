package com.growthpath.service;

import com.growthpath.client.dms.DmsFileClient;
import com.growthpath.domain.entity.Content;
import com.growthpath.dto.request.MediaSearchRequest;
import com.growthpath.repository.ContentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.growthpath.domain.entity.Content.ContentStatus.PUBLISHED;
import static com.growthpath.domain.entity.Content.ContentType.VIDEO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MediaServiceTest {
    private final ContentRepository contents = mock(ContentRepository.class);
    private final DmsFileClient dms = mock(DmsFileClient.class);
    private final MediaService media = new MediaService(contents, dms);

    @Test
    void fallsBackToLastPageAndMapsCardsWithoutContactingDms() {
        var sort = Sort.by(Sort.Direction.DESC, "publishedAt", "id");
        var requested = PageRequest.of(149, 6, sort);
        var last = PageRequest.of(1, 6, sort);
        var populated = mock(Content.class);
        when(populated.getId()).thenReturn(42L);
        when(populated.getTitle()).thenReturn("Published video");
        when(populated.getDurationSeconds()).thenReturn(125);
        when(populated.getCoverDocumentId()).thenReturn(UUID.randomUUID());

        when(contents.findPublishedVideos(4L, requested)).thenReturn(new PageImpl<>(List.of(), requested, 7));
        when(contents.findPublishedVideos(4L, last)).thenReturn(new PageImpl<>(List.of(populated), last, 7));

        var listing = media.getPublishedVideos(new MediaSearchRequest(4L, 150));

        assertThat(listing.page()).isEqualTo(2);
        assertThat(listing.previous()).isTrue();
        assertThat(listing.next()).isFalse();
        assertThat(listing.cards()).singleElement().satisfies(card -> {
            assertThat(card.id()).isEqualTo(42L);
            assertThat(card.title()).isEqualTo("Published video");
            assertThat(card.duration()).isEqualTo("02:05");
            assertThat(card.hasCover()).isTrue();
        });
        verifyNoInteractions(dms);
    }

    @Test
    void deniesAssetsWithoutAPublishedVideoBeforeCallingDms() {
        when(contents.findByIdAndContentTypeAndStatus(42L, VIDEO, PUBLISHED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> media.streamVideo(42L, null, false, new MockHttpServletResponse()))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(404));
        assertThatThrownBy(() -> media.streamCover(42L, false, new MockHttpServletResponse()))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(404));
        verifyNoInteractions(dms);
    }
}
