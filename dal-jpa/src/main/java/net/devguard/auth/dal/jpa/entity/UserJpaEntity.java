package net.devguard.auth.dal.jpa.entity;

import jakarta.persistence.*;
import lombok.*;
import net.devguard.auth.infra.AuthProvider;
import net.devguard.auth.infra.Role;

import java.time.LocalDateTime;

/**
 * JPA Entity for User persistence.
 *
 * DAL-JPA layer - database-specific implementation.
 * Contains JPA annotations for relational mapping.
 */
@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_user_email", columnList = "email", unique = true),
        @Index(name = "idx_user_username", columnList = "username", unique = true)
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 255)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    /** Nullable so existing rows stay valid after the schema update. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private AuthProvider authProvider;

    /** Nullable: only set for GOOGLE accounts. */
    @Column(name = "google_sub", length = 100)
    private String googleSub;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (role == null) {
            role = Role.USER;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
