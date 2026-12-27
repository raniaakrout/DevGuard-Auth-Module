package net.devguard.auth.dal.jpa.repository;

import lombok.RequiredArgsConstructor;
import net.devguard.auth.dal.api.PasswordResetTokenRepository;
import net.devguard.auth.dal.jpa.entity.PasswordResetTokenJpaEntity;
import net.devguard.auth.infra.PasswordResetToken;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * JPA implementation of PasswordResetTokenRepository.
 * Converts between the domain object and the JPA entity.
 */
@Repository
@RequiredArgsConstructor
public class PasswordResetTokenRepositoryJpaImpl implements PasswordResetTokenRepository {

    private final SpringDataPasswordResetTokenJpaRepository jpaRepository;

    @Override
    public PasswordResetToken save(PasswordResetToken token) {
        PasswordResetTokenJpaEntity saved = jpaRepository.save(toJpaEntity(token));
        return toDomainEntity(saved);
    }

    @Override
    public Optional<PasswordResetToken> findByTokenHash(String tokenHash) {
        return jpaRepository.findByTokenHash(tokenHash)
                .map(this::toDomainEntity);
    }

    @Override
    public void deleteByUserId(Long userId) {
        jpaRepository.deleteByUserId(userId);
    }

    private PasswordResetTokenJpaEntity toJpaEntity(PasswordResetToken domain) {
        return PasswordResetTokenJpaEntity.builder()
                .id(domain.getId())
                .userId(domain.getUserId())
                .tokenHash(domain.getTokenHash())
                .expiresAt(domain.getExpiresAt())
                .used(domain.isUsed())
                .createdAt(domain.getCreatedAt())
                .build();
    }

    private PasswordResetToken toDomainEntity(PasswordResetTokenJpaEntity jpa) {
        return PasswordResetToken.builder()
                .id(jpa.getId())
                .userId(jpa.getUserId())
                .tokenHash(jpa.getTokenHash())
                .expiresAt(jpa.getExpiresAt())
                .used(jpa.isUsed())
                .createdAt(jpa.getCreatedAt())
                .build();
    }
}
