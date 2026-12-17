package com.supporthub.web;

import com.supporthub.ticket.IllegalTicketTransitionException;
import com.supporthub.ticket.TicketNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Maps domain exceptions to friendly HTML pages for browser controllers.
 * The REST API has its own handler that returns RFC 9457 problem details.
 */
@ControllerAdvice(annotations = Controller.class)
public class WebExceptionHandler {

    @ExceptionHandler(TicketNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(TicketNotFoundException ex, Model model) {
        model.addAttribute("message", ex.getMessage());
        return "error/404";
    }

    @ExceptionHandler(IllegalTicketTransitionException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String conflict(IllegalTicketTransitionException ex, Model model) {
        model.addAttribute("message", ex.getMessage());
        return "error/409";
    }
}
