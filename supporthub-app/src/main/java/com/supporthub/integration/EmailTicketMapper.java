package com.supporthub.integration;

import com.supporthub.ticket.Category;
import com.supporthub.ticket.NewTicket;
import com.supporthub.ticket.Priority;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * Plain Java rules that turn an email into a ticket request. Keeping the rules in a
 * normal class (not inside the flow definition) makes them easy to unit test.
 */
@Component
public class EmailTicketMapper {

    private static final List<String> AUTO_REPLY_MARKERS =
            List.of("out of office", "automatic reply", "auto:", "undeliverable");
    private static final List<String> URGENT_WORDS =
            List.of("urgent", "outage", "down", "cannot log in");

    public boolean isAutoReply(InboundEmail email) {
        String subject = lower(email.subject());
        return AUTO_REPLY_MARKERS.stream().anyMatch(subject::contains);
    }

    public NewTicket toNewTicket(InboundEmail email) {
        String subject = email.subject() == null || email.subject().isBlank()
                ? "(no subject)" : email.subject().strip();
        if (subject.length() > 120) {
            subject = subject.substring(0, 117) + "...";
        }
        String body = email.body() == null || email.body().strip().length() < 10
                ? subject + "\n\n" + (email.body() == null ? "" : email.body())
                : email.body().strip();
        return new NewTicket(subject, body, priorityOf(email), categoryOf(email), email.from());
    }

    Priority priorityOf(InboundEmail email) {
        String text = lower(email.subject()) + " " + lower(email.body());
        boolean urgent = URGENT_WORDS.stream().anyMatch(text::contains);
        return urgent ? Priority.URGENT : Priority.MEDIUM;
    }

    Category categoryOf(InboundEmail email) {
        String text = lower(email.subject()) + " " + lower(email.body());
        if (text.contains("invoice") || text.contains("refund") || text.contains("charge")) {
            return Category.BILLING;
        }
        if (text.contains("password") || text.contains("log in") || text.contains("login")) {
            return Category.ACCOUNT;
        }
        return Category.TECHNICAL;
    }

    private static String lower(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT);
    }
}
