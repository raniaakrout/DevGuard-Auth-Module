package net.devguard.auth.infra.exception;

/**
 * Exception thrown when login credentials are invalid.
 *
 * Thrown when:
 * - User not found
 * - Password doesn't match
 * - Account is disabled
 */
public class InvalidCredentialsException extends AuthException {

    public InvalidCredentialsException() {
        super("Invalid email/username or password", "INVALID_CREDENTIALS");
    }

    public InvalidCredentialsException(String message) {
        super(message, "INVALID_CREDENTIALS");
    }
}
