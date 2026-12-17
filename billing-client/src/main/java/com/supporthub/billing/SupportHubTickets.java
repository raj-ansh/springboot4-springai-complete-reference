package com.supporthub.billing;

import org.springframework.security.oauth2.client.annotation.ClientRegistrationId;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/**
 * The part of the SupportHub API that the billing system uses. Every call carries
 * an access token obtained for the "supporthub" client registration.
 */
@ClientRegistrationId("supporthub")
@HttpExchange(url = "/api/tickets", accept = "application/json")
public interface SupportHubTickets {

    @GetExchange("/{id}")
    TicketSummary ticket(@PathVariable long id);

    record TicketSummary(long id, String subject, String status) {
    }
}
