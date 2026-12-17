package com.supporthub.integration;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetupTest;
import com.supporthub.ticket.TicketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * End-to-end test of the IMAP adapter against GreenMail, an in-process mail server.
 * A real email is delivered to the mailbox and the flow turns it into a ticket.
 */
@SpringBootTest(properties = {
        // GreenMail test ports: SMTP 3025, IMAP 3143. "%40" is the @ in the user name.
        "supporthub.mail.imap-url="
                + "imap://support%40supporthub.example:secret@localhost:3143/INBOX",
        "supporthub.mail.poll-interval=PT0.5S",
        "spring.flyway.locations=classpath:db/migration"
})
@ActiveProfiles("imap")
class ImapIntakeTest {

    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP_IMAP)
            .withConfiguration(GreenMailConfiguration.aConfig().withUser(
                    "support@supporthub.example", "support@supporthub.example", "secret"));

    @Autowired
    TicketRepository tickets;

    @Test
    void emailInTheMailboxBecomesATicket() {
        GreenMailUtil.sendTextEmailTest("support@supporthub.example",
                "erin@customer.example", "Refund for duplicate invoice",
                "Invoice 1043 was charged twice. Please refund one.");

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                assertThat(tickets.findAll()).anySatisfy(t -> {
                    assertThat(t.getRequesterEmail()).isEqualTo("erin@customer.example");
                    assertThat(t.getSubject()).isEqualTo("Refund for duplicate invoice");
                    assertThat(t.getCategory().name()).isEqualTo("BILLING");
                }));
    }
}
