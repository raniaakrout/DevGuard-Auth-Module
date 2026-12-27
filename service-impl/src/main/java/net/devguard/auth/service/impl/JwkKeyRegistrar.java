package net.devguard.auth.service.impl;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devguard.auth.dal.api.JwkRepository;
import net.devguard.auth.dal.api.JwkRepository.JwkData;
import org.springframework.stereotype.Component;

import java.security.interfaces.RSAPublicKey;
import java.util.Arrays;
import java.util.Base64;

/**
 * Persists the current public signing key at startup.
 *
 * The private key stays in {@link RsaKeyPairFactory} and is never written to
 * the database. Saving the same kid again updates the existing row.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwkKeyRegistrar {

    private final RsaKeyPairFactory keyFactory;
    private final JwkRepository jwkRepository;

    @PostConstruct
    public void registerCurrentKey() {
        RSAPublicKey publicKey = (RSAPublicKey) keyFactory.publicKey();
        jwkRepository.save(new JwkData(
                keyFactory.keyId(),
                base64Url(publicKey.getModulus().toByteArray()),
                base64Url(publicKey.getPublicExponent().toByteArray())));
        log.info("Registered public JWK {} in the database", keyFactory.keyId());
    }

    private String base64Url(byte[] value) {
        byte[] normalized = value;
        if (normalized.length > 1 && normalized[0] == 0) {
            normalized = Arrays.copyOfRange(normalized, 1, normalized.length);
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(normalized);
    }
}
