package net.devguard.auth.dal.jpa.repository;

import net.devguard.auth.dal.jpa.entity.UserJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA Repository for UserJpaEntity.
 *
 * Provides basic CRUD operations automatically.
 * Custom query methods defined here.
 */
@Repository
public interface SpringDataUserJpaRepository extends JpaRepository<UserJpaEntity, Long> {

    Optional<UserJpaEntity> findByEmail(String email);

    Optional<UserJpaEntity> findByUsername(String username);

    Optional<UserJpaEntity> findByEmailOrUsername(String email, String username);

    /**
     * Case-insensitive batch lookup: the caller passes lowercased emails.
     */
    @Query("select u from UserJpaEntity u where lower(u.email) in :emails")
    List<UserJpaEntity> findAllByEmailIn(@Param("emails") Collection<String> emails);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);
}
