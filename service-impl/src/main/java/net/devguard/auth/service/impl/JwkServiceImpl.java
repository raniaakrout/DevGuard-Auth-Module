package net.devguard.auth.service.impl;

import lombok.RequiredArgsConstructor;
import net.devguard.auth.dal.api.JwkRepository;
import net.devguard.auth.dal.api.JwkRepository.JwkData;
import net.devguard.auth.infra.Jwk;
import net.devguard.auth.infra.JwkSet;
import net.devguard.auth.service.api.JwkService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Builds the public JWKS from the keys persisted in the database.
 *
 * Only modulus and public exponent are exposed: no private component ever
 * leaves the signing key factory.
 */
@Service
@RequiredArgsConstructor
public class JwkServiceImpl implements JwkService {

    private final JwkRepository jwkRepository;

    @Override
    public JwkSet jwks() {
        List<Jwk> keys = jwkRepository.findAll().stream()
                .map(this::toJwk)
                .toList();
        return JwkSet.builder().keys(keys).build();
    }

    private Jwk toJwk(JwkData data) {
        return Jwk.builder()
                .kid(data.kid())
                .n(data.n())
                .e(data.e())
                .build();
    }
}
