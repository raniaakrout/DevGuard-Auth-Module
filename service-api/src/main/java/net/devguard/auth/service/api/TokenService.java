package net.devguard.auth.service.api;

import net.devguard.auth.infra.AuthTokens;
import net.devguard.auth.infra.User;

/**
 * Token service interface for JWT generation and validation.
 *
 * Service-API layer - published facade for token operations.
 * Other modules should depend on this interface, not the implementation.
 */
public interface TokenService {

    /**
     * Generate access and refresh tokens for a user.
     */
    AuthTokens generateTokens(User user);

    /**
     * Validate an access token and extract user information.
     *
     * @param token the JWT access token
     * @return User object with extracted information
     * @throws net.devguard.auth.infra.exception.InvalidTokenException if token is invalid
     * @throws net.devguard.auth.infra.exception.TokenExpiredException if token is expired
     */
    User validateAccessToken(String token);

    /**
     * Validate a refresh token and extract the user ID.
     *
     * @param token the refresh token
     * @return user ID
     * @throws net.devguard.auth.infra.exception.InvalidTokenException if token is invalid
     * @throws net.devguard.auth.infra.exception.TokenExpiredException if token is expired
     */
    Long validateRefreshToken(String token);

    /**
     * Extract token from Authorization header.
     *
     * @param authHeader the Authorization header value
     * @return the token without "Bearer " prefix
     */
    String extractTokenFromHeader(String authHeader);
}
