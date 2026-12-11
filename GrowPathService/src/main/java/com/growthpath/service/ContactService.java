package com.growthpath.service;

import com.growthpath.domain.entity.ContactMessage;
import com.growthpath.domain.repository.ContactMessageRepository;
import com.growthpath.web.ConsultationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

/** Validates and stores messages from the public contact form. */
@Service
public class ContactService {
    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_PHONE_INPUT_LENGTH = 40;
    public static final int MAX_EMAIL_LENGTH = 320;
    public static final int MAX_MESSAGE_LENGTH = 3000;
    public static final String OTHER_SUBJECT = "سایر موارد";

    private static final Logger log = LoggerFactory.getLogger(ContactService.class);
    private static final Pattern PHONE = Pattern.compile("\\+?[0-9]{7,15}");
    private static final Pattern EMAIL = Pattern.compile(
            "[A-Za-z0-9.!#$%&'*+/=?^_{|}~-]+@[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
                    + "([.][A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*");
    private final ContactMessageRepository messages;

    public ContactService(ContactMessageRepository messages) {
        this.messages = messages;
    }

    /** Stores a validated message as NEW. Validation errors contain only a field and public error text. */
    @Transactional
    public void submit(String name, String phone, String subject, String email, String message) {
        ContactMessage entry = new ContactMessage();
        entry.setFullName(requiredText(name, MAX_NAME_LENGTH, "name", "نام و نام خانوادگی را به‌درستی وارد کنید.", false));
        entry.setPhoneNumber(normalizePhone(phone));
        entry.setSubjectCode(subjectCode(subject));
        String address = email == null ? "" : email.strip();
        if (!address.isEmpty() && (address.length() > MAX_EMAIL_LENGTH || !EMAIL.matcher(address).matches())) {
            throw invalid("email", "نشانی ایمیل معتبر نیست.");
        }
        entry.setEmail(address.isEmpty() ? null : address);
        entry.setBody(requiredText(message, MAX_MESSAGE_LENGTH, "message",
                "متن پیام الزامی است و حداکثر ۳۰۰۰ نویسه می‌تواند داشته باشد.", true));
        messages.save(entry);
        log.debug("Stored a new public contact message");
    }

    private static String requiredText(String input, int limit, String field, String error, boolean multiline) {
        String value = input == null ? "" : input.strip();
        if (value.isEmpty() || value.length() > limit || value.chars().anyMatch(character ->
                Character.isISOControl(character) && !(multiline && (character == '\n' || character == '\r' || character == '\t')))) {
            throw invalid(field, error);
        }
        return value;
    }

    private static String normalizePhone(String input) {
        String phone = requiredText(input, MAX_PHONE_INPUT_LENGTH, "phone", "شماره تماس معتبر نیست.", false);
        var number = new StringBuilder();
        // Accept both Persian and Arabic-Indic digits and keep a canonical international prefix.
        for (int i = 0; i < phone.length(); i++) {
            char character = phone.charAt(i);
            int digit = Character.digit(character, 10);
            if (digit >= 0) {
                number.append(digit);
            } else if (character != ' ' && character != '-' && character != '(' && character != ')') {
                number.append(character);
            }
        }
        if (!PHONE.matcher(number).matches()) {
            throw invalid("phone", "شماره تماس معتبر نیست.");
        }
        return number.toString();
    }

    private static String subjectCode(String subject) {
        for (ConsultationType type : ConsultationType.values()) {
            if (type.label().equals(subject)) {
                return type.name();
            }
        }
        if (OTHER_SUBJECT.equals(subject)) {
            return "OTHER";
        }
        throw invalid("subject", "موضوع پیام را از فهرست انتخاب کنید.");
    }

    private static InvalidSubmission invalid(String field, String message) {
        log.debug("Rejected public contact form: field={}", field);
        return new InvalidSubmission(field, message);
    }

    /** Validation error intended for display by the public form. */
    public static final class InvalidSubmission extends RuntimeException {
        private final String field;

        private InvalidSubmission(String field, String message) {
            super(message);
            this.field = field;
        }

        /** Returns the form field associated with this error. */
        public String field() {
            return field;
        }
    }
}
