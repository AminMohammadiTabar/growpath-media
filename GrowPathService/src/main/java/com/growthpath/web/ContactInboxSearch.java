package com.growthpath.web;

import com.growthpath.domain.entity.ContactMessage;
import com.growthpath.domain.entity.ContactMessage.ContactStatus;
import com.growthpath.domain.repository.ContactMessageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Locale;

/** Resolves the displayed Persian subject labels to their stored codes for inbox search. */
@Component
public class ContactInboxSearch {

    private final ContactMessageRepository messages;

    /** Creates the inbox search with the persisted message repository. */
    public ContactInboxSearch(ContactMessageRepository messages) {
        this.messages = messages;
    }

    /** Searches message fields and Persian subjects with the requested filter and pagination. */
    public Page<ContactMessage> search(ContactStatus status, String query, Pageable pageable) {
        if (query == null || query.isBlank()) {
            return messages.search(status, query, pageable);
        }

        String term = normalize(query);
        var subjectCodes = new ArrayList<String>();
        for (ConsultationType subject : ConsultationType.values()) {
            if (normalize(subject.label()).contains(term)) {
                subjectCodes.add(subject.name());
            }
        }
        if (normalize("سایر موارد").contains(term)) {
            subjectCodes.add("OTHER");
        }
        return messages.search(status, query, subjectCodes, pageable);
    }

    private static String normalize(String text) {
        return text.replace('ي', 'ی').replace('ى', 'ی').replace('ك', 'ک').replace("\u200c", "")
                .strip().toLowerCase(Locale.ROOT);
    }
}
