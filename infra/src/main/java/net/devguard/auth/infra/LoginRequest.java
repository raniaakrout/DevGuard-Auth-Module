package net.devguard.auth.infra;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * Login request DTO.
 *
 * Used for user authentication.
 * Accepts either email or username as identifier.
 *
 * Part of the Infra layer - shared across layers.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginRequest {

    /**
     * User email or username.
     */
    @NotBlank(message = "Email or username is required")
    private String emailOrUsername;

    /**
     * User password.
     */
    @NotBlank(message = "Password is required")
    private String password;
}
