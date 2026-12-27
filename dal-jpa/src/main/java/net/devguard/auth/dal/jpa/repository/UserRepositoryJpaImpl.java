package net.devguard.auth.dal.jpa.repository;

import lombok.RequiredArgsConstructor;
import net.devguard.auth.dal.api.UserRepository;
import net.devguard.auth.dal.jpa.entity.UserJpaEntity;
import net.devguard.auth.infra.User;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * JPA implementation of UserRepository.
 *
 * Bridges the DAL-API interface with JPA implementation.
 * Converts between domain entities (User) and JPA entities (UserJpaEntity).
 */
@Repository
@RequiredArgsConstructor
public class UserRepositoryJpaImpl implements UserRepository {

    private final SpringDataUserJpaRepository jpaRepository;

    @Override
    public User save(User user) {
        UserJpaEntity jpaEntity = toJpaEntity(user);
        UserJpaEntity saved = jpaRepository.save(jpaEntity);
        return toDomainEntity(saved);
    }

    @Override
    public Optional<User> findById(Long id) {
        return jpaRepository.findById(id)
                .map(this::toDomainEntity);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpaRepository.findByEmail(email)
                .map(this::toDomainEntity);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return jpaRepository.findByUsername(username)
                .map(this::toDomainEntity);
    }

    @Override
    public Optional<User> findByEmailOrUsername(String emailOrUsername) {
        return jpaRepository.findByEmailOrUsername(emailOrUsername, emailOrUsername)
                .map(this::toDomainEntity);
    }

    @Override
    public List<User> findAll() {
        return jpaRepository.findAll().stream()
                .map(this::toDomainEntity)
                .toList();
    }

    @Override
    public boolean existsById(Long id) {
        return jpaRepository.existsById(id);
    }

    @Override
    public List<User> findAllByEmailIn(Collection<String> emails) {
        return jpaRepository.findAllByEmailIn(emails).stream()
                .map(this::toDomainEntity)
                .toList();
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpaRepository.existsByEmail(email);
    }

    @Override
    public boolean existsByUsername(String username) {
        return jpaRepository.existsByUsername(username);
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public long count() {
        return jpaRepository.count();
    }

    // Conversion methods

    private UserJpaEntity toJpaEntity(User domain) {
        return UserJpaEntity.builder()
                .id(domain.getId())
                .email(domain.getEmail())
                .username(domain.getUsername())
                .password(domain.getPassword())
                .role(domain.getRole())
                .authProvider(domain.getAuthProvider())
                .googleSub(domain.getGoogleSub())
                .enabled(domain.isEnabled())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .build();
    }

    private User toDomainEntity(UserJpaEntity jpa) {
        return User.builder()
                .id(jpa.getId())
                .email(jpa.getEmail())
                .username(jpa.getUsername())
                .password(jpa.getPassword())
                .role(jpa.getRole())
                .authProvider(jpa.getAuthProvider())
                .googleSub(jpa.getGoogleSub())
                .enabled(jpa.isEnabled())
                .createdAt(jpa.getCreatedAt())
                .updatedAt(jpa.getUpdatedAt())
                .build();
    }
}
