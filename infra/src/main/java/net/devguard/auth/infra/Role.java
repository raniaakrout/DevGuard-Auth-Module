package net.devguard.auth.infra;

/**
 * User role enum for authorization.
 *
 * Part of the Infra layer - shared across all layers.
 * No dependencies on other module layers.
 */
public enum Role {

    /**
     * Standard user with basic access.
     */
    USER,

    /**
     * Administrator with full access.
     */
    ADMIN,

}
