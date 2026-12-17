package com.supporthub;

import com.supporthub.integration.InboundEmail;
import com.supporthub.integration.SupportEmailGateway;
import com.supporthub.messaging.UrgentTicketNotifier;
import com.supporthub.ops.IntakeControl;
import com.supporthub.ticket.Category;
import com.supporthub.ticket.NewTicket;
import com.supporthub.ticket.Priority;
import com.supporthub.ticket.Ticket;
import com.supporthub.ticket.TicketRepository;
import com.supporthub.ticket.TicketService;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Full application tests: the real context with H2, Flyway (including demo data),
 * the embedded Artemis broker, Spring Integration and Actuator.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class SupportHubApplicationTests {

    @Autowired MockMvcTester mvc;
    @Autowired TicketService ticketService;
    @Autowired TicketRepository ticketRepository;
    @Autowired UrgentTicketNotifier urgentNotifier;
    @Autowired SupportEmailGateway emailGateway;
    @Autowired IntakeControl intake;
    @Autowired MeterRegistry meters;

    @AfterEach
    void resumeIntake() {
        intake.resume();
    }

    @Test
    void demoDataIsLoadedByFlyway() {
        assertThat(ticketRepository.count()).isGreaterThanOrEqualTo(3);
    }

    @Test
    void urgentTicketsAreDeliveredToTheNotifierOverJms() {
        Ticket ticket = ticketService.open(new NewTicket("Checkout is down",
                "Every customer gets an error at checkout.", Priority.URGENT,
                Category.TECHNICAL, "ops@customer.example"));

        await().atMost(Duration.ofSeconds(10))
               .until(() -> urgentNotifier.pagedTicketIds().contains(ticket.getId()));
    }

    @Test
    void lowPriorityTicketsAreFilteredOutByTheMessageSelector() throws InterruptedException {
        Ticket ticket = ticketService.open(new NewTicket("Typo on pricing page",
                "There is a typo in the second paragraph.", Priority.LOW,
                Category.OTHER, "reader@customer.example"));
        Thread.sleep(500);
        assertThat(urgentNotifier.pagedTicketIds()).doesNotContain(ticket.getId());
    }

    @Test
    void openingTicketsIncrementsTheBusinessCounter() {
        double before = openedCount("HIGH", "BILLING");
        ticketService.open(new NewTicket("Double charge", "I was charged twice this month.",
                Priority.HIGH, Category.BILLING, "pay@customer.example"));
        assertThat(openedCount("HIGH", "BILLING")).isEqualTo(before + 1);
    }

    /**
     * Names every tag: other test classes share this cached context and may already have
     * opened, say, an URGENT billing ticket, which is a different counter.
     */
    private double openedCount(String priority, String category) {
        var counter = meters.find("supporthub.tickets.opened")
                .tags("priority", priority, "category", category).counter();
        return counter == null ? 0 : counter.count();
    }

    @Test
    void emailsBecomeTickets(CapturedOutput output) {
        long before = ticketRepository.count();
        emailGateway.submit(new InboundEmail("dana@customer.example",
                "Cannot log in since this morning",
                "I reset my password but still cannot log in."));

        assertThat(ticketRepository.count()).isEqualTo(before + 1);
        Ticket latest = ticketRepository.findAll().getLast();
        assertThat(latest.getRequesterEmail()).isEqualTo("dana@customer.example");
        assertThat(latest.getCategory()).isEqualTo(Category.ACCOUNT);
        assertThat(latest.getPriority()).isEqualTo(Priority.URGENT);
        assertThat(latest.getCreatedBy()).isEqualTo("system");
        // The router sent the urgent ticket down the extra notification branch.
        assertThat(output).contains("Urgent ticket #" + latest.getId() + " arrived by email");
    }

    @Test
    void autoRepliesAndPausedIntakeAreDiscarded() {
        long before = ticketRepository.count();
        double discarded = meters.counter("supporthub.email.discarded").count();

        emailGateway.submit(new InboundEmail("bot@customer.example",
                "Out of office", "Back Monday."));
        intake.pause();
        emailGateway.submit(new InboundEmail("x@customer.example",
                "Real problem", "Something is broken here."));

        assertThat(ticketRepository.count()).isEqualTo(before);
        assertThat(meters.counter("supporthub.email.discarded").count())
                .isEqualTo(discarded + 2);
    }

    @Test
    void healthIsPublicButDetailsAreHidden() {
        assertThat(mvc.get().uri("/actuator/health"))
                .hasStatusOk()
                .bodyJson().doesNotHavePath("$.components");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminsSeeHealthDetailsIncludingTheBacklogIndicator() {
        assertThat(mvc.get().uri("/actuator/health"))
                .hasStatusOk()
                .bodyJson().hasPath("$.components.ticketBacklog.details.activeTickets");
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customEndpointRequiresAdmin() {
        assertThat(mvc.get().uri("/actuator/tickets")).hasStatus(403);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void customEndpointReportsQueueSummary() {
        assertThat(mvc.get().uri("/actuator/tickets"))
                .hasStatusOk()
                .bodyJson().hasPath("$.activeByPriority");
    }

    @Test
    void livenessAndReadinessProbesAreAvailable() {
        assertThat(mvc.get().uri("/actuator/health/liveness")).hasStatusOk();
        assertThat(mvc.get().uri("/actuator/health/readiness")).hasStatusOk();
    }
}
