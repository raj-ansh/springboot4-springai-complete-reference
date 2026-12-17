package com.supporthub.messaging;

import com.supporthub.ticket.Category;
import com.supporthub.ticket.NewTicket;
import com.supporthub.ticket.Priority;
import com.supporthub.ticket.Ticket;
import com.supporthub.ticket.TicketOpened;
import com.supporthub.ticket.TicketService;
import jakarta.jms.TextMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jms.core.JmsClient;
import org.springframework.jms.core.JmsTemplate;

import java.util.Collections;
import java.util.Optional;

import static com.supporthub.messaging.TicketEventPublisher.OPENED_QUEUE;
import static org.assertj.core.api.Assertions.assertThat;

/** What actually travels over JMS, and what happens to messages nobody selects. */
@SpringBootTest
class TicketMessagingTest {

    @Autowired TicketService tickets;
    @Autowired JmsTemplate jmsTemplate;
    @Autowired JmsClient jms;

    @Test
    void eventsTravelAsJsonTextWithATypeProperty() throws Exception {
        Ticket ticket = open("Typo in the footer", Priority.LOW);

        // Browsing reads messages without consuming them.
        TextMessage message = jmsTemplate.browseSelected(OPENED_QUEUE,
                "priority = 'LOW'", (session, browser) -> {
                    TextMessage found = null;
                    for (Object each : Collections.list(browser.getEnumeration())) {
                        var text = (TextMessage) each;
                        if (text.getText().contains("\"ticketId\":" + ticket.getId() + ",")) {
                            found = text;
                        }
                    }
                    return found;
                });

        assertThat(message.getText()).contains("\"subject\":\"Typo in the footer\"");
        assertThat(message.getStringProperty("_type")).isEqualTo(TicketOpened.class.getName());
        assertThat(message.getStringProperty("priority")).isEqualTo("LOW");
    }

    @Test
    void messagesThatNoListenerSelectsStayOnTheQueue() {
        Ticket ticket = open("Logo is slightly blurry", Priority.LOW);

        // Nobody listens for LOW tickets, so the message is still waiting.
        Optional<TicketOpened> waiting;
        do {
            waiting = jms.destination(OPENED_QUEUE).withReceiveTimeout(2_000)
                    .receive("priority = 'LOW'", TicketOpened.class);
        } while (waiting.isPresent() && waiting.get().ticketId() != ticket.getId());

        assertThat(waiting).hasValueSatisfying(event ->
                assertThat(event.subject()).isEqualTo("Logo is slightly blurry"));
    }

    private Ticket open(String subject, Priority priority) {
        return tickets.open(new NewTicket(subject, "Reported by a customer.", priority,
                Category.OTHER, "reader@customer.example"));
    }
}
