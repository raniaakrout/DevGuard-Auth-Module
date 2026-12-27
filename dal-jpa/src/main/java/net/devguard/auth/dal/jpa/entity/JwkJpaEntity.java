package net.devguard.auth.dal.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * JPA entity for a public JWK. The kid is the natural key: saving the same kid
 * twice updates the row instead of creating a duplicate.
 */
@Entity
@Table(name = "jwk_keys")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JwkJpaEntity {

    @Id
    @Column(name = "kid", nullable = false, length = 200)
    private String kid;

    @Column(name = "n", nullable = false, length = 2048)
    private String n;

    @Column(name = "e", nullable = false, length = 64)
    private String e;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
