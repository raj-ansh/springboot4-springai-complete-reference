package com.supporthub.reactive;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.Map;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.rsocket.server.port=0")
@AutoConfigureWebTestClient
class LiveTicketApiTest {

    static final Consumer<HttpHeaders> VIEWER = h -> h.setBasicAuth("viewer", "viewer-pass");
    static final Consumer<HttpHeaders> AGENT = h -> h.setBasicAuth("agent", "agent-pass");

    @Autowired
    WebTestClient web;

    @LocalServerPort
    int port;

    @Autowired
    AgentRepository agents;

    @Test
    void anonymousCallersAreChallenged() {
        web.get().uri("/api/live-tickets").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void viewersCanReadButNotWrite() {
        web.get().uri("/api/live-tickets").headers(VIEWER)
           .exchange().expectStatus().isOk();
        web.post().uri("/api/live-tickets").headers(VIEWER)
           .contentType(MediaType.APPLICATION_JSON)
           .bodyValue(Map.of("subject", "x", "priority", "LOW"))
           .exchange().expectStatus().isForbidden();
    }

    @Test
    void agentsCreateAndAssignTickets() {
        Agent agent = agents.save(new Agent(null, "Arjun")).block();

        LiveTicket created = web.post().uri("/api/live-tickets")
                .headers(AGENT)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("subject", "Login loop", "priority", "HIGH"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(LiveTicket.class).returnResult().getResponseBody();

        web.post().uri("/api/live-tickets/{id}/assign/{agent}", created.id(), agent.id())
           .headers(AGENT)
           .exchange()
           .expectStatus().isOk()
           .expectBody().jsonPath("$.status").isEqualTo("IN_PROGRESS")
                        .jsonPath("$.agentId").isEqualTo(agent.id());
    }

    @Test
    void invalidRequestsAreRejected() {
        web.post().uri("/api/live-tickets").headers(AGENT)
           .contentType(MediaType.APPLICATION_JSON)
           .bodyValue(Map.of("subject", "", "priority", "SOMEDAY"))
           .exchange()
           .expectStatus().isBadRequest()
           .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
           .expectBody()
           .jsonPath("$.detail").isEqualTo("Invalid request content.")
           .jsonPath("$.errors.length()").isEqualTo(2)
           .jsonPath("$.errors[0]").value(e -> assertThat((String) e).startsWith("priority: "))
           .jsonPath("$.errors[1]").isEqualTo("subject: must not be blank");
    }

    @Test
    void assigningAnUnknownAgentIs404NotA500() {
        LiveTicket created = web.post().uri("/api/live-tickets").headers(AGENT)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("subject", "Printer offline", "priority", "LOW"))
                .exchange()
                .expectBody(LiveTicket.class).returnResult().getResponseBody();

        web.post().uri("/api/live-tickets/{id}/assign/999999", created.id()).headers(AGENT)
           .exchange()
           .expectStatus().isNotFound()
           .expectBody().jsonPath("$.detail").isEqualTo("Unknown ticket or agent");
    }

    @Test
    void unknownTicketIs404() {
        web.get().uri("/api/live-tickets/999999").headers(VIEWER)
           .exchange().expectStatus().isNotFound();
    }

    @Test
    void functionalRouteReturnsStats() {
        web.get().uri("/api/stats").headers(VIEWER)
           .exchange().expectStatus().isOk().expectBody().jsonPath("$.active").exists();
    }

    @Test
    void serverSentEventsDeliverNewTicketsToAWebClient() {
        WebClient client = WebClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultHeaders(AGENT)
                .build();

        Flux<LiveTicket> stream = client.get().uri("/api/live-tickets/stream")
                .accept(MediaType.TEXT_EVENT_STREAM)
                .retrieve()
                .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<LiveTicket>>() { })
                .filter(sse -> sse.data() != null)
                .map(ServerSentEvent::data);

        StepVerifier.create(stream.take(1))
                .then(() -> client.post().uri("/api/live-tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(Map.of("subject", "Streamed!", "priority", "URGENT"))
                        .retrieve().toBodilessEntity()
                        .delaySubscription(Duration.ofMillis(300))
                        .subscribe())
                .assertNext(t -> assertThat(t.subject()).isEqualTo("Streamed!"))
                .verifyComplete();
    }
}
