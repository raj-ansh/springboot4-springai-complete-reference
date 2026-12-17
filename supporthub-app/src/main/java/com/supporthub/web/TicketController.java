package com.supporthub.web;

import com.supporthub.config.SupportHubProperties;
import com.supporthub.ticket.Category;
import com.supporthub.ticket.NewTicket;
import com.supporthub.ticket.Priority;
import com.supporthub.ticket.Ticket;
import com.supporthub.ticket.TicketService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Customer-facing pages: list my tickets, open a ticket, view one ticket, add a comment.
 */
@Controller
@RequestMapping("/tickets")
public class TicketController {

    private final TicketService tickets;
    private final SupportHubProperties properties;

    public TicketController(TicketService tickets, SupportHubProperties properties) {
        this.tickets = tickets;
        this.properties = properties;
    }

    /** Values every page rendered by this controller can use in its form controls. */
    @ModelAttribute
    void referenceData(Model model) {
        model.addAttribute("priorities", Priority.values());
        model.addAttribute("categories", Category.values());
    }

    @GetMapping
    public String myTickets(@AuthenticationPrincipal UserDetails user,
                            @RequestParam(defaultValue = "0") int page, Model model) {
        var pageable = PageRequest.of(Math.max(page, 0), properties.pageSize());
        model.addAttribute("page", tickets.ticketsFor(user.getUsername(), pageable));
        return "tickets/list";
    }

    @GetMapping("/new")
    public String newTicketForm(@AuthenticationPrincipal UserDetails user, Model model) {
        model.addAttribute("ticket", NewTicket.blank(user.getUsername()));
        return "tickets/new";
    }

    /**
     * Post/Redirect/Get: after a successful POST we redirect, so refreshing the
     * browser cannot submit the same ticket twice.
     */
    @PostMapping
    public String openTicket(@AuthenticationPrincipal UserDetails user,
                             @Valid @ModelAttribute("ticket") NewTicket form,
                             BindingResult errors,
                             RedirectAttributes redirect) {
        if (!form.requesterEmail().equalsIgnoreCase(user.getUsername())) {
            errors.rejectValue("requesterEmail", "mismatch",
                               "You can only open tickets for yourself");
        }
        if (errors.hasErrors()) {
            return "tickets/new";
        }
        Ticket saved = tickets.open(form);
        redirect.addFlashAttribute("message",
                "Ticket #" + saved.getId() + " created. We'll be in touch.");
        return "redirect:/tickets/" + saved.getId();
    }

    @GetMapping("/{id}")
    public String ticket(@PathVariable long id, @AuthenticationPrincipal UserDetails user,
                         Model model) {
        model.addAttribute("ticket", visibleTicket(id, user));
        return "tickets/detail";
    }

    @PostMapping("/{id}/comments")
    public String comment(@PathVariable long id, @RequestParam String body,
                          @AuthenticationPrincipal UserDetails user,
                          RedirectAttributes redirect) {
        if (body.isBlank()) {
            redirect.addFlashAttribute("error", "A comment cannot be empty");
        } else {
            visibleTicket(id, user); // the visibility rule applies to writing as well
            tickets.comment(id, user.getUsername(), body.strip());
        }
        return "redirect:/tickets/" + id;
    }

    /** Agents see every ticket; customers only their own. Others get "not found". */
    private Ticket visibleTicket(long id, UserDetails user) {
        boolean agent = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> a.equals("ROLE_AGENT") || a.equals("ROLE_ADMIN"));
        return agent ? tickets.get(id) : tickets.getForRequester(id, user.getUsername());
    }
}
