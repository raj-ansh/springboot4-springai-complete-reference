package com.supporthub.integration;

import com.supporthub.ops.IntakeControl;
import com.supporthub.ticket.NewTicket;
import com.supporthub.ticket.Priority;
import com.supporthub.ticket.Ticket;
import com.supporthub.ticket.TicketService;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.annotation.IntegrationComponentScan;
import org.springframework.integration.dsl.IntegrationFlow;

/**
 * The email-to-ticket pipeline, expressed with Spring Integration's Java DSL:
 *
 * <pre>
 *  gateway / IMAP adapter
 *        -> filter (drop auto-replies, honour "intake paused")
 *        -> transformer (InboundEmail -> NewTicket)
 *        -> service activator (TicketService.open)
 *        -> router (URGENT tickets get an extra notification step)
 * </pre>
 */
@Configuration
@IntegrationComponentScan
public class EmailIntakeConfig {

    private static final Logger log = LoggerFactory.getLogger(EmailIntakeConfig.class);

    @Bean
    IntegrationFlow supportEmailFlow(EmailTicketMapper mapper, TicketService tickets,
                                     IntakeControl intake, MeterRegistry meters) {
        return flow -> flow
                .filter(InboundEmail.class,
                        email -> !intake.isPaused() && !mapper.isAutoReply(email),
                        filter -> filter.discardFlow(discarded -> discarded.handle(message -> {
                            meters.counter("supporthub.email.discarded").increment();
                            log.debug("Discarded email: {}", message.getPayload());
                        })))
                .transform(InboundEmail.class, mapper::toNewTicket)
                .handle(NewTicket.class, (request, headers) -> tickets.open(request))
                .route(Ticket.class, ticket -> ticket.getPriority() == Priority.URGENT,
                        router -> router
                                .subFlowMapping(true, urgent -> urgent.handle(message ->
                                        log.warn("Urgent ticket #{} arrived by email",
                                                ((Ticket) message.getPayload()).getId())))
                                .subFlowMapping(false, normal -> normal.nullChannel()));
    }
}
