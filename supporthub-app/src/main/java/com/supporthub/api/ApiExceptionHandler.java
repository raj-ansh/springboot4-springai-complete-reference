package com.supporthub.api;

import com.supporthub.ticket.IllegalTicketTransitionException;
import com.supporthub.ticket.TicketNotFoundException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.Comparator;
import java.util.List;

/**
 * Converts exceptions from the REST API into RFC 9457 "problem details" JSON.
 * Extending {@link ResponseEntityExceptionHandler} also gives problem details for
 * Spring MVC's own errors, such as validation failures and unreadable JSON.
 */
@RestControllerAdvice(assignableTypes = TicketApiController.class)
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String TYPE_BASE = "https://supporthub.example.com/problems/";

    /** One entry per invalid field, so clients can show the message next to the input. */
    public record FieldProblem(String field, String message) {
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = ex.getBody();
        problem.setType(URI.create(TYPE_BASE + "validation"));
        problem.setTitle("Invalid ticket data");
        List<FieldProblem> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new FieldProblem(e.getField(), e.getDefaultMessage()))
                .sorted(Comparator.comparing(FieldProblem::field))
                .toList();
        problem.setProperty("errors", errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    @ExceptionHandler(TicketNotFoundException.class)
    ProblemDetail notFound(TicketNotFoundException ex) {
        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setType(URI.create(TYPE_BASE + "ticket-not-found"));
        problem.setTitle("Ticket not found");
        problem.setProperty("ticketId", ex.getTicketId());
        return problem;
    }

    @ExceptionHandler(IllegalTicketTransitionException.class)
    ProblemDetail illegalTransition(IllegalTicketTransitionException ex) {
        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setType(URI.create(TYPE_BASE + "illegal-transition"));
        problem.setTitle("Status change not allowed");
        return problem;
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail concurrentUpdate(ObjectOptimisticLockingFailureException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "The ticket was changed by someone else. Reload it and try again.");
        problem.setType(URI.create(TYPE_BASE + "concurrent-update"));
        problem.setTitle("Concurrent update");
        return problem;
    }
}
