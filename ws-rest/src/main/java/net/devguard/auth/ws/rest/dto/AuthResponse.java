package net.devguard.auth.ws.rest.dto;

import lombok.*;
import net.devguard.auth.infra.Role;

import java.time.LocalDateTime;

/**
 * User response DTO for REST API.
 *
 * WS-REST layer - HTTP-specific response object.
 * Separates API contract from domain entity.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthResponse {

    private Long id;
    private String email;
    private String username;
    private Role role;
    private boolean enabled;
    private LocalDateTime createdAt;

    /**
     * Remove sensitive information like password.
     */
    public static AuthResponse fromUser(net.devguard.auth.infra.User user) {
        return AuthResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .username(user.getUsername())
                .role(user.getRole())
                .enabled(user.isEnabled())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
