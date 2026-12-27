package net.devguard.auth.dal.api;

import net.devguard.auth.infra.User;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for User persistence.
 *
 * DAL-API layer - defines WHAT data operations are available.
 * No implementation details (JPA, MongoDB, etc.).
 *
 * Depends on: infra (User domain entity)
 */
public interface UserRepository {

    /**
     * Save a user (create or update).
     */
    User save(User user);

    /**
     * Find user by ID.
     */
    Optional<User> findById(Long id);

    /**
     * Find user by email.
     */
    Optional<User> findByEmail(String email);

    /**
     * Find user by username.
     */
    Optional<User> findByUsername(String username);

    /**
     * Find user by email or username.
     */
    Optional<User> findByEmailOrUsername(String emailOrUsername);

    /**
     * Find all users.
     */
    List<User> findAll();

    /**
     * Check if user exists by ID.
     */
    boolean existsById(Long id);

    /**
     * Find all users whose email matches any of the given values.
     *
     * <p>Matching is case-insensitive: implementations must compare the
     * lowercased email, so the caller can pass normalized values.</p>
     */
    List<User> findAllByEmailIn(Collection<String> emails);

    /**
     * Check if user exists by email.
     */
    boolean existsByEmail(String email);

    /**
     * Check if user exists by username.
     */
    boolean existsByUsername(String username);

    /**
     * Delete user by ID.
     */
    void deleteById(Long id);

    /**
     * Count total users.
     */
    long count();
}
