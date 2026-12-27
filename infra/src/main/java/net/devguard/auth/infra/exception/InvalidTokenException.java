package net.devguard.auth.infra.exception;

/**
 * Exception thrown when a JWT or refresh token is invalid.
 *
 * Thrown when:
 * - Token is malformed
 * - Token signature is invalid
 * - Token references an unknown signing key
 * - Token type does not match the operation
 */
public class InvalidTokenException extends AuthException {

    private final String tokenType;

    public InvalidTokenException(String message) {
        super(message, "INVALID_TOKEN");
        this.tokenType = "UNKNOWN";
    }

    public InvalidTokenException(String message, String tokenType) {
        super(message, "INVALID_TOKEN");
        this.tokenType = tokenType;
    }

    public String getTokenType() {
        return tokenType;
    }
}
