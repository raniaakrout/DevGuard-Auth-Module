package net.devguard.auth.infra;

import lombok.*;

/**
 * Authentication tokens response DTO.
 *
 * Returned after successful login or token refresh.
 * Contains both access token (JWT) and refresh token.
 *
 * Part of the Infra layer - shared across layers.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthTokens {

    /**
     * JWT access token for API authentication.
     */
    private String accessToken;

    /**
     * Refresh token for obtaining new access tokens.
     */
    private String refreshToken;

    /**
     * Token type (always "Bearer").
     */
    @Builder.Default
    private String tokenType = "Bearer";

    /**
     * Access token expiration time in milliseconds.
     */
    private Long expiresIn;

    /**
     * Refresh token expiration time in milliseconds.
     */
    private Long refreshExpiresIn;
}
