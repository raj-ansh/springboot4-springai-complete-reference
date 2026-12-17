package com.supporthub.user;

/**
 * Roles in SupportHub. The role hierarchy in {@code SecurityConfig} makes
 * ADMIN imply AGENT, and AGENT imply CUSTOMER.
 */
public enum Role {
    CUSTOMER, AGENT, ADMIN
}
