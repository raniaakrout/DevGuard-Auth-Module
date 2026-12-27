package net.devguard.auth.service.impl;

import net.devguard.auth.dal.api.JwkRepository;
import net.devguard.auth.dal.api.JwkRepository.JwkData;

import java.security.interfaces.RSAPublicKey;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Test helpers standing in for the JWK database. */
final class JwkFixtures {

    private JwkFixtures() {
    }

    static JwkRepository repositoryFor(RsaKeyPairFactory factory) {
        RSAPublicKey key = (RSAPublicKey) factory.publicKey();
        JwkData data = new JwkData(
                factory.keyId(),
                base64Url(key.getModulus().toByteArray()),
                base64Url(key.getPublicExponent().toByteArray()));
        JwkRepository repository = mock(JwkRepository.class);
        when(repository.findByKid(factory.keyId())).thenReturn(Optional.of(data));
        when(repository.findAll()).thenReturn(List.of(data));
        return repository;
    }

    private static String base64Url(byte[] value) {
        byte[] normalized = value;
        if (normalized.length > 1 && normalized[0] == 0) {
            normalized = Arrays.copyOfRange(normalized, 1, normalized.length);
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(normalized);
    }
}
