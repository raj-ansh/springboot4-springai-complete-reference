package com.supporthub.integration;

import com.supporthub.ticket.Category;
import com.supporthub.ticket.NewTicket;
import com.supporthub.ticket.Priority;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmailTicketMapperTest {

    private final EmailTicketMapper mapper = new EmailTicketMapper();

    private static InboundEmail email(String subject, String body) {
        return new InboundEmail("a@x.com", subject, body);
    }

    @Test
    void detectsAutoReplies() {
        assertThat(mapper.isAutoReply(email("Automatic reply: holiday", ""))).isTrue();
        assertThat(mapper.isAutoReply(email("Printer broken", ""))).isFalse();
    }

    @Test
    void mapsKeywordsToPriorityAndCategory() {
        NewTicket t = mapper.toNewTicket(email("Outage!", "Our invoice page is down."));
        assertThat(t.priority()).isEqualTo(Priority.URGENT);
        assertThat(t.category()).isEqualTo(Category.BILLING);
        assertThat(t.requesterEmail()).isEqualTo("a@x.com");
    }

    @Test
    void shortBodiesAreExpandedSoTheTicketIsStillUseful() {
        NewTicket t = mapper.toNewTicket(email("Help with export", "pls"));
        assertThat(t.description()).startsWith("Help with export").contains("pls");
    }

    @Test
    void longSubjectsAreTruncated() {
        NewTicket t = mapper.toNewTicket(email("x".repeat(200), "A sufficiently long body."));
        assertThat(t.subject()).hasSize(120).endsWith("...");
    }
}
