package net.devguard.auth.dal.api;

import net.devguard.auth.infra.PasswordResetToken;

import java.util.Optional;

/**
 * Repository interface for password reset tokens.
 *
 * DAL-API layer: defines WHAT is needed, not how it is stored.
 */
public interface PasswordResetTokenRepository {

    PasswordResetToken save(PasswordResetToken token);

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    /** Remove every outstanding reset token of a user (a new request replaces old ones). */
    void deleteByUserId(Long userId);
}
