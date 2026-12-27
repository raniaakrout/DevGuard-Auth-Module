package net.devguard.auth.infra;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * Refresh token request DTO.
 *
 * Used to obtain a new access token using a refresh token.
 *
 * Part of the Infra layer - shared across layers.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefreshTokenRequest {

    /**
     * Valid refresh token.
     */
    @NotBlank(message = "Refresh token is required")
    private String refreshToken;
}
