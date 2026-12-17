package com.supporthub.api;

import com.supporthub.security.SecurityConfig;
import com.supporthub.ticket.Category;
import com.supporthub.ticket.NewTicket;
import com.supporthub.ticket.Priority;
import com.supporthub.ticket.Ticket;
import com.supporthub.ticket.TicketNotFoundException;
import com.supporthub.ticket.TicketService;
import com.supporthub.config.SupportHubProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(TicketApiController.class)
@Import(SecurityConfig.class)
class TicketApiControllerTest {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    TicketService tickets;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    UserDetailsService userDetailsService; // used by remember-me

    /** Slices ignore @ConfigurationPropertiesScan on the main class, so register explicitly. */
    @TestConfiguration
    @EnableConfigurationProperties(SupportHubProperties.class)
    static class Properties {
    }

    private static Ticket ticket(long id) {
        Ticket t = new Ticket("VPN drops", "The VPN disconnects every ten minutes.",
                Priority.HIGH, Category.TECHNICAL, "carla@customer.example");
        ReflectionTestUtils.setField(t, "id", id);
        return t;
    }

    @Test
    void requestsWithoutATokenGet401() {
        assertThat(mvc.get().uri("/api/tickets/1")).hasStatus(401);
    }

    @Test
    void readScopeCanReadATicket() {
        given(tickets.get(1L)).willReturn(ticket(1L));
        assertThat(mvc.get().uri("/api/tickets/1")
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_tickets.read"))))
                .hasStatusOk()
                .bodyJson().extractingPath("$.subject").isEqualTo("VPN drops");
    }

    @Test
    void readScopeCannotCreateTickets() {
        assertThat(mvc.post().uri("/api/tickets")
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_tickets.read")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .hasStatus(403);
    }

    @Test
    void unknownTicketReturnsProblemDetails() {
        given(tickets.get(99L)).willThrow(new TicketNotFoundException(99L));
        assertThat(mvc.get().uri("/api/tickets/99")
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_tickets.read"))))
                .hasStatus(404)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.title").isEqualTo("Ticket not found");
    }

    @Test
    void invalidBodyReturns400ProblemDetails() {
        assertThat(mvc.post().uri("/api/tickets")
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_tickets.write")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"subject":"","description":"x","priority":"HIGH",
                         "category":"TECHNICAL","requesterEmail":"not-an-email"}
                        """))
                .hasStatus(400)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson()
                .hasPathSatisfying("$.errors[*].field", fields -> assertThat(fields)
                        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                        .containsExactly("description", "requesterEmail", "subject"));
    }

    @Test
    void writeScopeCreatesTicketWithLocationHeader() {
        given(tickets.open(any(NewTicket.class))).willReturn(ticket(5L));
        assertThat(mvc.post().uri("/api/tickets")
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_tickets.write")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"subject":"VPN drops",
                         "description":"The VPN disconnects every ten minutes.",
                         "priority":"HIGH","category":"TECHNICAL",
                         "requesterEmail":"carla@customer.example"}
                        """))
                .hasStatus(201)
                .headers().hasValue("Location", "http://localhost/api/tickets/5");
    }

    @Test
    void version2ReturnsTheLighterRepresentation() {
        given(tickets.get(1L)).willReturn(ticket(1L));
        assertThat(mvc.get().uri("/api/tickets/1").header("API-Version", "2")
                .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_tickets.read"))))
                .hasStatusOk()
                .bodyJson().doesNotHavePath("$.description")
                .hasPathSatisfying("$.status",
                        status -> assertThat(status).asString().isEqualTo("OPEN"));
    }
}
