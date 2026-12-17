package com.supporthub.web;

import com.supporthub.security.SecurityConfig;
import com.supporthub.ticket.Category;
import com.supporthub.ticket.NewTicket;
import com.supporthub.ticket.Priority;
import com.supporthub.ticket.Ticket;
import com.supporthub.ticket.TicketNotFoundException;
import com.supporthub.ticket.TicketService;
import com.supporthub.user.UserService;
import com.supporthub.config.SupportHubProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

/**
 * A web "slice" test: controllers, Thymeleaf and Spring Security, with the service
 * layer replaced by Mockito mocks. {@link MockMvcTester} offers AssertJ-style checks.
 */
@WebMvcTest(controllers = {TicketController.class, AgentController.class})
@Import(SecurityConfig.class)
class TicketControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    TicketService tickets;

    @MockitoBean
    UserService users;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    UserDetailsService userDetailsService; // used by remember-me

    /** Slices ignore @ConfigurationPropertiesScan on the main class, so register explicitly. */
    @TestConfiguration
    @EnableConfigurationProperties(SupportHubProperties.class)
    static class Properties {
    } // required by the API filter chain, unused here

    @Test
    void anonymousVisitorsAreSentToTheLoginPage() {
        assertThat(mvc.get().uri("/tickets"))
                .hasStatus3xxRedirection()
                .redirectedUrl().endsWith("/login");
    }

    @Test
    @WithMockUser(username = "carla@customer.example", roles = "CUSTOMER")
    void customerSeesTheNewTicketForm() {
        assertThat(mvc.get().uri("/tickets/new"))
                .hasStatusOk()
                .hasViewName("tickets/new")
                .bodyText().contains("Open a ticket");
    }

    @Test
    @WithMockUser(username = "carla@customer.example", roles = "CUSTOMER")
    void invalidFormIsRedisplayedWithErrors() {
        assertThat(mvc.post().uri("/tickets").with(csrf())
                .param("subject", "")
                .param("description", "short")
                .param("priority", "HIGH")
                .param("category", "BILLING")
                .param("requesterEmail", "carla@customer.example"))
                .hasStatusOk()
                .hasViewName("tickets/new")
                .model().extractingBindingResult("ticket")
                .hasFieldErrors("subject", "description");
        verify(tickets, never()).open(any());
    }

    @Test
    @WithMockUser(username = "carla@customer.example", roles = "CUSTOMER")
    void validFormCreatesTicketAndRedirects() {
        Ticket saved = new Ticket("Invoice missing", "I cannot find my March invoice.",
                Priority.MEDIUM, Category.BILLING, "carla@customer.example");
        ReflectionTestUtils.setField(saved, "id", 42L);
        given(tickets.open(any(NewTicket.class))).willReturn(saved);

        assertThat(mvc.post().uri("/tickets").with(csrf())
                .param("subject", "Invoice missing")
                .param("description", "I cannot find my March invoice.")
                .param("priority", "MEDIUM")
                .param("category", "BILLING")
                .param("requesterEmail", "carla@customer.example"))
                .hasStatus3xxRedirection()
                .hasRedirectedUrl("/tickets/42")
                .flash().containsKey("message");
    }

    @Test
    @WithMockUser(username = "carla@customer.example", roles = "CUSTOMER")
    void postingWithoutCsrfTokenIsRejected() {
        assertThat(mvc.post().uri("/tickets")
                .param("subject", "x"))
                .hasStatus(403);
    }

    @Test
    @WithMockUser(username = "carla@customer.example", roles = "CUSTOMER")
    void customersCannotOpenTheAgentQueue() {
        assertThat(mvc.get().uri("/agent/queue")).hasStatus(403);
    }

    @Test
    @WithMockUser(username = "ada@supporthub.example", roles = "ADMIN")
    void adminsInheritAgentAccessThroughTheRoleHierarchy() {
        given(tickets.queue(any())).willReturn(Page.empty());
        given(tickets.activeByPriority()).willReturn(List.of());
        assertThat(mvc.get().uri("/agent/queue")).hasStatusOk().hasViewName("agent/queue");
    }

    @Test
    @WithMockUser(username = "carla@customer.example", roles = "CUSTOMER")
    void customersOnlySeeTheirOwnTickets() {
        given(tickets.getForRequester(7L, "carla@customer.example"))
                .willThrow(new TicketNotFoundException(7L));
        assertThat(mvc.get().uri("/tickets/7")).hasStatus(404).hasViewName("error/404");
        verify(tickets, never()).get(anyLong());
    }
}
