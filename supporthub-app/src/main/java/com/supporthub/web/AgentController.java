package com.supporthub.web;

import com.supporthub.config.SupportHubProperties;
import com.supporthub.ticket.Status;
import com.supporthub.ticket.TicketService;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * The agent work queue. URL rules restrict /agent/** to agents, and the service
 * methods carry {@code @PreAuthorize} as a second line of defence.
 */
@Controller
@RequestMapping("/agent")
public class AgentController {

    private final TicketService tickets;
    private final SupportHubProperties properties;

    public AgentController(TicketService tickets, SupportHubProperties properties) {
        this.tickets = tickets;
        this.properties = properties;
    }

    @GetMapping("/queue")
    public String queue(@RequestParam(defaultValue = "0") int page, Model model) {
        var pageable = PageRequest.of(Math.max(page, 0), properties.pageSize());
        model.addAttribute("page", tickets.queue(pageable));
        model.addAttribute("byPriority", tickets.activeByPriority());
        return "agent/queue";
    }

    @PostMapping("/tickets/{id}/assign")
    public String assignToMe(@PathVariable long id,
                             @AuthenticationPrincipal UserDetails agent) {
        tickets.assign(id, agent.getUsername());
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/status")
    public String changeStatus(@PathVariable long id, @RequestParam Status status) {
        tickets.changeStatus(id, status);
        return "redirect:/tickets/" + id;
    }
}
