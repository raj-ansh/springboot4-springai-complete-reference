package com.supporthub.api;

import com.supporthub.ticket.NewTicket;
import com.supporthub.ticket.Ticket;
import com.supporthub.ticket.TicketService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * JSON API used by integrations and the mobile app. Callers authenticate with
 * OAuth 2 access tokens; see {@code SecurityConfig#apiSecurity}.
 */
@RestController
@RequestMapping(path = "/api/tickets", produces = "application/json")
public class TicketApiController {

    private final TicketService tickets;

    public TicketApiController(TicketService tickets) {
        this.tickets = tickets;
    }

    /** The agent queue, paged. {@code PagedModel} gives a stable JSON structure for pages. */
    @GetMapping
    public PagedModel<TicketListItem> queue(
            @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        Page<TicketListItem> page = tickets.queue(pageable).map(TicketListItem::from);
        return new PagedModel<>(page);
    }

    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable long id) {
        return TicketResponse.from(tickets.get(id));
    }

    /** Version 2 of the same resource: a lighter summary (Framework 7 API versioning). */
    @GetMapping(path = "/{id}", version = "2")
    public TicketSummaryV2 getV2(@PathVariable long id) {
        Ticket t = tickets.get(id);
        return new TicketSummaryV2(t.getId(), t.getSubject(), t.getStatus().name(),
                t.getPriority().name());
    }

    public record TicketSummaryV2(long id, String subject, String status, String priority) {
    }

    /** Returns 201 Created with a Location header pointing at the new resource. */
    @PostMapping(consumes = "application/json")
    @ApiResponse(responseCode = "201", description = "Created; see the Location header")
    public ResponseEntity<TicketResponse> create(@Valid @RequestBody NewTicket request) {
        Ticket saved = tickets.open(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(TicketResponse.from(saved));
    }

    @PatchMapping(path = "/{id}/status", consumes = "application/json")
    public TicketResponse changeStatus(@PathVariable long id,
                                       @Valid @RequestBody StatusChange change) {
        return TicketResponse.from(tickets.changeStatus(id, change.status()));
    }
}
