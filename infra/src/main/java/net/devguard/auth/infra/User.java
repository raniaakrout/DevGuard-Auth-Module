package net.devguard.auth.infra;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

/**
 * User domain entity.
 *
 * Part of the Infra layer - shared domain model.
 * No dependencies on persistence frameworks or other module layers.
 *
 * This is a pure domain object, not a JPA entity.
 * JPA annotations belong in dal-jpa layer.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    private Long id;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    private String username;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    private Role role;

    /** LOCAL by default, GOOGLE when the account was created from Google sign-in. */
    private AuthProvider authProvider;

    /** Stable Google subject id, only for GOOGLE accounts. */
    private String googleSub;

    private boolean enabled;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
