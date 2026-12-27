package net.devguard.auth.dal.jpa.repository;

import lombok.RequiredArgsConstructor;
import net.devguard.auth.dal.api.JwkRepository;
import net.devguard.auth.dal.jpa.entity.JwkJpaEntity;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** JPA implementation of the JWK persistence contract. */
@Repository
@RequiredArgsConstructor
public class JwkRepositoryJpaImpl implements JwkRepository {

    private final SpringDataJwkRepository jpaRepository;

    @Override
    public JwkData save(JwkData jwk) {
        return toData(jpaRepository.save(toEntity(jwk)));
    }

    @Override
    public Optional<JwkData> findByKid(String kid) {
        return jpaRepository.findById(kid).map(this::toData);
    }

    @Override
    public List<JwkData> findAll() {
        return jpaRepository.findAll().stream().map(this::toData).toList();
    }

    private JwkJpaEntity toEntity(JwkData data) {
        return JwkJpaEntity.builder()
                .kid(data.kid())
                .n(data.n())
                .e(data.e())
                .build();
    }

    private JwkData toData(JwkJpaEntity entity) {
        return new JwkData(entity.getKid(), entity.getN(), entity.getE());
    }
}
