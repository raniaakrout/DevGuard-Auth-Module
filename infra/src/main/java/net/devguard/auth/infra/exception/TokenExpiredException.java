package net.devguard.auth.infra.exception;

/**
 * Exception thrown when a JWT or refresh token has expired.
 */
public class TokenExpiredException extends AuthException {

    private final String tokenType;

    public TokenExpiredException(String tokenType) {
        super(String.format("%s token has expired", tokenType), "TOKEN_EXPIRED");
        this.tokenType = tokenType;
    }

    public String getTokenType() {
        return tokenType;
    }
}
