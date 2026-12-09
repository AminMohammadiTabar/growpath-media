package com.growthpath.domain.repository;

import com.growthpath.domain.entity.Category;
import com.growthpath.domain.entity.Content;
import com.growthpath.domain.entity.ContentLike;
import com.growthpath.domain.entity.ContentLikeId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Executes Spring Data's derived queries against persisted composite keys. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class ContentLikeRepositoryTest {

    @Autowired
    private CategoryRepository categories;

    @Autowired
    private ContentRepository contents;

    @Autowired
    private ContentLikeRepository likes;

    @Test
    void countsByContentAndFindsOnlyTheRequestedContentAndUserPair() {
        Category category = new Category();
        category.setName("Like test " + UUID.randomUUID());
        categories.save(category);
        Long firstContentId = saveContent(category, "First article").getId();
        Long secondContentId = saveContent(category, "Second article").getId();
        UUID firstUser = UUID.randomUUID();
        UUID secondUser = UUID.randomUUID();

        assertThat(likes.countById_ContentId(firstContentId)).isZero();

        // Repeat one user across contents and one content across users.
        likes.saveAllAndFlush(List.of(
                new ContentLike(firstContentId, firstUser),
                new ContentLike(firstContentId, secondUser),
                new ContentLike(secondContentId, firstUser)
        ));

        assertThat(likes.countById_ContentId(firstContentId)).isEqualTo(2);
        assertThat(likes.countById_ContentId(secondContentId)).isEqualTo(1);
        assertThat(likes.findById_ContentIdAndId_UserId(secondContentId, firstUser)
                .map(ContentLike::getId))
                .contains(new ContentLikeId(secondContentId, firstUser));
        assertThat(likes.findById_ContentIdAndId_UserId(secondContentId, secondUser)).isEmpty();
    }

    private Content saveContent(Category category, String title) {
        Content content = new Content();
        content.setCategory(category);
        content.setContentType(Content.ContentType.ARTICLE);
        content.setTitle(title);
        content.setSlug(UUID.randomUUID().toString());
        content.setBody("Test article body");
        return contents.save(content);
    }
}
