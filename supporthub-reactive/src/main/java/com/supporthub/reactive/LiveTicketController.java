package com.supporthub.reactive;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.support.WebExchangeBindException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Annotated WebFlux controller. It looks like Spring MVC, but handler methods return
 * Mono/Flux and run on a small number of event-loop threads, so they must never block.
 */
@RestController
@RequestMapping("/api/live-tickets")
public class LiveTicketController {

    private final LiveTicketService service;

    public LiveTicketController(LiveTicketService service) {
        this.service = service;
    }

    public record OpenRequest(@NotBlank String subject,
                              @Pattern(regexp = "LOW|MEDIUM|HIGH|URGENT") String priority) {
    }

    @GetMapping
    public Flux<LiveTicket> openTickets() {
        return service.open();
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<LiveTicket>> one(@PathVariable long id) {
        return service.find(id)
                      .map(ResponseEntity::ok)
                      .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<LiveTicket> open(@Valid @RequestBody OpenRequest request) {
        return service.open(request.subject(), request.priority());
    }

    @PostMapping("/{id}/assign/{agentId}")
    public Mono<LiveTicket> assign(@PathVariable long id, @PathVariable long agentId) {
        return service.assign(id, agentId);
    }

    /** Adds the failed fields to the standard 400 problem, as Chapter 10 did for MVC. */
    @ExceptionHandler(WebExchangeBindException.class)
    ProblemDetail invalidRequest(WebExchangeBindException e) {
        ProblemDetail problem = e.getBody();
        problem.setProperty("errors", e.getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .sorted()
                .toList());
        return problem;
    }

    /** The service signals "no such ticket or agent" with an exception; that is a 404. */
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail unknownTicketOrAgent(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /**
     * Server-Sent Events: the browser keeps one HTTP connection open and receives
     * each change as it happens. Comments every 15 s act as a keep-alive.
     */
    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<LiveTicket>> stream() {
        Flux<ServerSentEvent<LiveTicket>> updates = service.changes()
                .map(t -> ServerSentEvent.builder(t)
                        .event("ticket")
                        .id(String.valueOf(t.id()))
                        .build());
        Flux<ServerSentEvent<LiveTicket>> keepAlive = service.heartbeat(Duration.ofSeconds(15))
                .map(i -> ServerSentEvent.<LiveTicket>builder().comment("keep-alive").build());
        return Flux.merge(updates, keepAlive);
    }
}
