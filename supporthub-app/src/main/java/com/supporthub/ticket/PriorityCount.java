package com.supporthub.ticket;

/**
 * Number of active tickets with a given priority. Built by a JPQL constructor expression.
 */
public record PriorityCount(Priority priority, long count) {
}
