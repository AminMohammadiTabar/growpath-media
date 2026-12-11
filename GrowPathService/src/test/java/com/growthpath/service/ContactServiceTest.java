package com.growthpath.service;

import com.growthpath.dto.request.ContactMessageRequest;
import com.growthpath.exception.InvalidContactSubmissionException;

import com.growthpath.domain.entity.ContactMessage;
import com.growthpath.domain.entity.ContactMessage.ContactStatus;
import com.growthpath.repository.ContactMessageRepository;
import com.growthpath.domain.type.ConsultationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;


import static org.assertj.core.api.Assertions.assertThat;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.Mockito.mock;

import static org.mockito.Mockito.verify;

import static org.mockito.Mockito.verifyNoInteractions;

class ContactServiceTest {
    private final ContactMessageRepository messages = mock(ContactMessageRepository.class);
    private final ContactService service = new ContactService(messages);

    @Test
    void storesNewMessageWithNormalizedPhoneAndStableSubject() {
        service.submit(new ContactMessageRequest("  نام فرستنده  ", "+۹۸ (۹۱۲) ۱۲۳-۴۵۶۷", ConsultationType.PARENTING.label(), " ", "سطر اول\nسطر دوم"));

        var saved = ArgumentCaptor.forClass(ContactMessage.class);
        verify(messages).save(saved.capture());
        assertThat(saved.getValue()).satisfies(entry -> {
            assertThat(entry.getFullName()).isEqualTo("نام فرستنده");
            assertThat(entry.getPhoneNumber()).isEqualTo("+989121234567");
            assertThat(entry.getSubjectCode()).isEqualTo("PARENTING");
            assertThat(entry.getEmail()).isNull();
            assertThat(entry.getBody()).isEqualTo("سطر اول\nسطر دوم");
            assertThat(entry.getStatus()).isEqualTo(ContactStatus.NEW);
        });
    }

    @Test
    void supportsOtherSubjectWithOptionalEmailProvided() {
        service.submit(new ContactMessageRequest("نام", "۰۹۱۲۱۲۳۴۵۶۷", ContactService.OTHER_SUBJECT, " sender@example.invalid ", "پیام"));
        var saved = ArgumentCaptor.forClass(ContactMessage.class);
        verify(messages).save(saved.capture());
        assertThat(saved.getValue().getSubjectCode()).isEqualTo("OTHER");
        assertThat(saved.getValue().getEmail()).isEqualTo("sender@example.invalid");
    }

    @ParameterizedTest
    @ValueSource(strings = {"name", "phone", "subject", "email", "message"})
    void rejectsInvalidSubmissionsWithoutWriting(String field) {
        assertThatThrownBy(() -> service.submit(new ContactMessageRequest(
                field.equals("name") ? " " : "نام",
                field.equals("phone") ? "۱۲۳abc" : "09121234567",
                field.equals("subject") ? "UNKNOWN" : ContactService.OTHER_SUBJECT,
                field.equals("email") ? "bad address" : "",
                field.equals("message") ? "x".repeat(ContactService.MAX_MESSAGE_LENGTH + 1) : "پیام")))
                .isInstanceOfSatisfying(InvalidContactSubmissionException.class,
                        error -> assertThat(error.field()).isEqualTo(field));
        verifyNoInteractions(messages);
    }
}
