package com.supporthub.ticket;

import java.util.EnumSet;
import java.util.Set;

/**
 * The life cycle of a ticket. Each status knows which statuses it may move to,
 * so invalid transitions are rejected in one place instead of in every caller.
 */
public enum Status {
    OPEN, IN_PROGRESS, RESOLVED, CLOSED;

    /** Statuses that still need work from an agent. */
    public static final Set<Status> ACTIVE = EnumSet.of(OPEN, IN_PROGRESS);

    public boolean canMoveTo(Status next) {
        return switch (this) {
            case OPEN -> next == IN_PROGRESS || next == RESOLVED || next == CLOSED;
            case IN_PROGRESS -> next == RESOLVED || next == OPEN;
            case RESOLVED -> next == CLOSED || next == OPEN;
            case CLOSED -> false;
        };
    }
}
