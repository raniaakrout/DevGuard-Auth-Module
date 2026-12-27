package net.devguard.auth.dal.api;

import net.devguard.auth.infra.User;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Repository interface for RefreshToken persistence.
 *
 * DAL-API layer - defines WHAT data operations are available.
 * No implementation details (JPA, MongoDB, etc.).
 *
 * Depends on: infra (User domain entity)
 */
public interface RefreshTokenRepository {

    /**
     * Save a refresh token.
     */
    RefreshTokenData save(RefreshTokenData token);

    /**
     * Find refresh token by token string.
     */
    Optional<RefreshTokenData> findByToken(String token);

    /**
     * Find all refresh tokens for a user.
     */
    java.util.List<RefreshTokenData> findByUserId(Long userId);

    /**
     * Check if refresh token exists.
     */
    boolean existsByToken(String token);

    /**
     * Delete refresh token by token string.
     */
    void deleteByToken(String token);

    /**
     * Delete all refresh tokens for a user.
     */
    void deleteByUserId(Long userId);

    /**
     * Delete all expired refresh tokens.
     */
    int deleteExpiredTokens(LocalDateTime now);

    /**
     * Refresh token data transfer object.
     */
    record RefreshTokenData(
            Long id,
            String token,
            Long userId,
            LocalDateTime expiresAt,
            LocalDateTime createdAt,
            boolean revoked
    ) {

        public static RefreshTokenData create(String token, Long userId, LocalDateTime expiresAt) {
            return new RefreshTokenData(null, token, userId, expiresAt, LocalDateTime.now(), false);
        }

        public boolean isExpired() {
            return expiresAt.isBefore(LocalDateTime.now());
        }

        public boolean isValid() {
            return !revoked && !isExpired();
        }
    }
}
