package com.supporthub.client;

/**
 * What the customer directory returns. Unknown JSON fields are ignored by default,
 * so the directory can add fields without breaking SupportHub.
 */
public record CustomerProfile(String email, String company, Tier tier) {

    public enum Tier { STANDARD, BUSINESS, ENTERPRISE }
}
