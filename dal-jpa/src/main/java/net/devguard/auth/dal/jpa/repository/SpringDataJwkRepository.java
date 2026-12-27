package net.devguard.auth.dal.jpa.repository;

import net.devguard.auth.dal.jpa.entity.JwkJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Spring Data access for public JWKs. kid is the primary key. */
@Repository
public interface SpringDataJwkRepository extends JpaRepository<JwkJpaEntity, String> {
}
