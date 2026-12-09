package com.growthpath.domain.repository;

import com.growthpath.domain.entity.Category;
import com.growthpath.domain.entity.Comment;
import com.growthpath.domain.entity.Comment.CommentStatus;
import com.growthpath.domain.entity.ContactMessage;
import com.growthpath.domain.entity.ContactMessage.ContactStatus;
import com.growthpath.domain.entity.Content;
import com.growthpath.domain.entity.Content.ContentStatus;
import com.growthpath.domain.entity.Content.ContentType;
import com.growthpath.domain.entity.SiteSettings;
import com.growthpath.web.ContactInboxSearch;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Checks that persisted searches and form boundaries match the approved UI on PostgreSQL. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class UiDataModelAlignmentTest {

    private static final PageRequest FIRST_PAGE = PageRequest.of(0, 10);

    @Autowired private CategoryRepository categories;
    @Autowired private ContentRepository contents;
    @Autowired private CommentRepository comments;
    @Autowired private ContactMessageRepository messages;
    @Autowired private ContactInboxSearch inbox;
    @Autowired private SiteSettingsRepository settings;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void contentSearchMatchesSummaryAndTreatsPercentAsLiteral() {
        Content article = saveContent(ContentType.ARTICLE, "مطالعه", "مهارت‌های كودك 100%");

        assertThat(contents.search(ContentType.ARTICLE, ContentStatus.DRAFT, article.getCategory().getId(),
                "مهارتهای کودک", FIRST_PAGE)).extracting(Content::getId).containsExactly(article.getId());
        assertThat(contents.search(ContentType.ARTICLE, ContentStatus.DRAFT, article.getCategory().getId(),
                "100%", FIRST_PAGE)).extracting(Content::getId).containsExactly(article.getId());
        assertThat(contents.search(ContentType.ARTICLE, ContentStatus.DRAFT, article.getCategory().getId(),
                "100_", FIRST_PAGE)).isEmpty();
    }

    @Test
    void inboxSearchMatchesEmailMessageAndPersianSubjectLabel() {
        ContactMessage message = new ContactMessage();
        message.setFullName("فرستنده");
        message.setPhoneNumber("09120000000");
        message.setEmail("inbox-probe@example.invalid");
        message.setSubjectCode("PARENT_SKILLS");
        message.setBody("متن پیگیری خانواده");
        messages.save(message);

        for (String query : List.of("فرستنده", "INBOX-PROBE", "مهارتهای فرزندپروری", "PARENT_SKILLS", "پیگیری خانواده")) {
            assertThat(inbox.search(ContactStatus.NEW, query, FIRST_PAGE))
                    .extracting(ContactMessage::getId).contains(message.getId());
        }
        assertThat(inbox.search(ContactStatus.RESOLVED, "مهارتهای فرزندپروری", FIRST_PAGE))
                .extracting(ContactMessage::getId).doesNotContain(message.getId());
    }

    @Test
    void commentSearchFiltersTypeAndFindsTextTitleAndResolvedAuthAuthor() {
        Content article = saveContent(ContentType.ARTICLE, "عنوان آزمایشی دیدگاه", null);
        UUID author = UUID.randomUUID();
        Comment comment = new Comment();
        comment.setContent(article);
        comment.setAuthorUserId(author);
        comment.setBody("موضوع دیگر");
        comments.save(comment);

        assertThat(comments.search(CommentStatus.PENDING, ContentType.ARTICLE, "عنوان آزمایشی",
                List.of(), FIRST_PAGE)).extracting(Comment::getId).contains(comment.getId());
        assertThat(comments.search(CommentStatus.PENDING, ContentType.ARTICLE, "موضوع دیگر",
                List.of(), FIRST_PAGE)).extracting(Comment::getId).contains(comment.getId());
        assertThat(comments.search(CommentStatus.PENDING, ContentType.ARTICLE, "نام از Auth",
                List.of(author), FIRST_PAGE)).extracting(Comment::getId).containsExactly(comment.getId());
        assertThat(comments.search(CommentStatus.PENDING, ContentType.VIDEO, "نام از Auth",
                List.of(author), FIRST_PAGE)).extracting(Comment::getId).doesNotContain(comment.getId());
    }

    @Test
    void acceptsSeoAndSettingsValuesAtTheFormLimits() {
        Content article = saveContent(ContentType.ARTICLE, "SEO input", null);
        article.setSeoTitle("a".repeat(120));
        article.setSeoDescription("b".repeat(300));
        contents.flush();

        SiteSettings site = settings.findById(SiteSettings.SINGLETON_ID).orElseThrow();
        String domainLabel = "b".repeat(63);
        String email = "a".repeat(60) + "@" + domainLabel + ("." + domainLabel).repeat(3) + ".tld";
        assertThat(email).hasSize(320);
        site.setContactPhone("1".repeat(24));
        site.setContactEmail(email);
        site.setContactRecipientEmail(email);
        site.setContactEmailEnabled(true);
        settings.flush();

        assertThat(jdbc.queryForObject("SELECT length(seo_description) FROM contents WHERE id = ?",
                Integer.class, article.getId())).isEqualTo(300);
        assertThat(jdbc.queryForObject("SELECT length(contact_recipient_email) FROM site_settings WHERE id = 1",
                Integer.class)).isEqualTo(320);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"not-an-email", "person@-example.com"})
    void databaseRejectsEnabledNotificationsWithInvalidRecipient(String recipient) {
        assertThatThrownBy(() -> jdbc.update("""
                UPDATE site_settings SET contact_email_enabled = TRUE, contact_recipient_email = ? WHERE id = 1
                """, recipient))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_site_settings_notification_recipient");
    }

    @Test
    void settingsEntityRejectsEnabledNotificationsWithoutRecipient() {
        SiteSettings site = settings.findById(SiteSettings.SINGLETON_ID).orElseThrow();
        site.setContactRecipientEmail(null);
        site.setContactEmailEnabled(true);

        assertThatThrownBy(settings::flush)
                .isInstanceOf(InvalidDataAccessApiUsageException.class)
                .hasRootCauseInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("recipient email");
    }

    @Test
    void databaseRejectsPublishedContentWithoutItsFirstPublicationDate() {
        Content article = saveContent(ContentType.ARTICLE, "Article", null);

        assertThatThrownBy(() -> jdbc.update("UPDATE contents SET status = 'PUBLISHED' WHERE id = ?",
                article.getId()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_contents_published_ready");
    }

    @Test
    void databaseRejectsPublishedVideoWithoutAFileReference() {
        Content video = saveContent(ContentType.VIDEO, "Video", null);

        assertThatThrownBy(() -> jdbc.update("""
                UPDATE contents SET status = 'PUBLISHED', published_at = CURRENT_TIMESTAMP WHERE id = ?
                """, video.getId()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_contents_published_ready");
    }

    private Content saveContent(ContentType type, String title, String summary) {
        Category category = new Category();
        category.setName(UUID.randomUUID().toString());
        categories.save(category);

        Content content = new Content();
        content.setCategory(category);
        content.setContentType(type);
        content.setTitle(title);
        content.setSlug(UUID.randomUUID().toString());
        content.setSummary(summary);
        return contents.save(content);
    }
}
