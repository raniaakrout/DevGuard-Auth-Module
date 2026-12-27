package net.devguard.auth.infra;

/**
 * How a user account was created and authenticates.
 *
 * LOCAL  : email + password stored in auth_guard.
 * GOOGLE : identity verified by Google; the local password is unusable.
 */
public enum AuthProvider {
    LOCAL,
    GOOGLE
}
