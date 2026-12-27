package net.devguard.auth.dal.jpa.repository;

import lombok.RequiredArgsConstructor;
import net.devguard.auth.dal.api.RefreshTokenRepository;
import net.devguard.auth.dal.jpa.entity.RefreshTokenJpaEntity;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * JPA implementation of RefreshTokenRepository.
 *
 * Bridges the DAL-API interface with JPA implementation.
 * Converts between domain DTOs and JPA entities.
 */
@Repository
@RequiredArgsConstructor
public class RefreshTokenRepositoryJpaImpl implements RefreshTokenRepository {

    private final SpringDataRefreshTokenRepository jpaRepository;

    @Override
    public RefreshTokenData save(RefreshTokenData token) {
        RefreshTokenJpaEntity jpaEntity = toJpaEntity(token);
        RefreshTokenJpaEntity saved = jpaRepository.save(jpaEntity);
        return toDomainData(saved);
    }

    @Override
    public Optional<RefreshTokenData> findByToken(String token) {
        return jpaRepository.findByToken(token)
                .map(this::toDomainData);
    }

    @Override
    public List<RefreshTokenData> findByUserId(Long userId) {
        return jpaRepository.findByUserId(userId).stream()
                .map(this::toDomainData)
                .toList();
    }

    @Override
    public boolean existsByToken(String token) {
        return jpaRepository.existsByToken(token);
    }

    @Override
    @Transactional
    public void deleteByToken(String token) {
        jpaRepository.deleteByToken(token);
    }

    @Override
    @Transactional
    public void deleteByUserId(Long userId) {
        jpaRepository.deleteByUserId(userId);
    }

    @Override
    @Transactional
    public int deleteExpiredTokens(LocalDateTime now) {
        return jpaRepository.deleteExpiredTokens(now);
    }

    // Conversion methods

    private RefreshTokenJpaEntity toJpaEntity(RefreshTokenData data) {
        return RefreshTokenJpaEntity.builder()
                .id(data.id())
                .token(data.token())
                .userId(data.userId())
                .expiresAt(data.expiresAt())
                .createdAt(data.createdAt())
                .revoked(data.revoked())
                .build();
    }

    private RefreshTokenData toDomainData(RefreshTokenJpaEntity jpa) {
        return new RefreshTokenData(
                jpa.getId(),
                jpa.getToken(),
                jpa.getUserId(),
                jpa.getExpiresAt(),
                jpa.getCreatedAt(),
                jpa.isRevoked()
        );
    }
}
