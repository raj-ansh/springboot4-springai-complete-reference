package com.supporthub.ticket;

/**
 * How quickly a ticket needs attention. Declared from least to most urgent so that
 * {@link #compareTo(Enum)} orders tickets naturally.
 */
public enum Priority {
    LOW, MEDIUM, HIGH, URGENT
}
