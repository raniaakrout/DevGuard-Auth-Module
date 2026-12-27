package net.devguard.auth.dal.jpa.repository;

import net.devguard.auth.dal.jpa.entity.PasswordResetTokenJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Spring Data interface for password reset tokens (DAL-JPA internal detail). */
public interface SpringDataPasswordResetTokenJpaRepository
        extends JpaRepository<PasswordResetTokenJpaEntity, Long> {

    Optional<PasswordResetTokenJpaEntity> findByTokenHash(String tokenHash);

    void deleteByUserId(Long userId);
}
