package com.supporthub.integration;

/**
 * A support email reduced to the fields SupportHub needs. The IMAP adapter produces
 * these from real mail; tests and other channels can send them directly.
 */
public record InboundEmail(String from, String subject, String body) {
}
