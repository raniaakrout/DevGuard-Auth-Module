package net.devguard.auth.infra;

import lombok.*;

import java.time.LocalDateTime;

/**
 * Single-use, short-lived password reset token.
 *
 * Only the SHA-256 hash of the raw token is stored, never the raw token.
 * Part of the Infra layer: pure domain object, no persistence annotations.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PasswordResetToken {

    private Long id;

    private Long userId;

    /** SHA-256 hex of the raw token sent by email. */
    private String tokenHash;

    private LocalDateTime expiresAt;

    private boolean used;

    private LocalDateTime createdAt;
}
