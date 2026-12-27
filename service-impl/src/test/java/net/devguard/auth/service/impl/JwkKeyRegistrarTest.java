package net.devguard.auth.service.impl;

import net.devguard.auth.dal.api.JwkRepository;
import net.devguard.auth.dal.api.JwkRepository.JwkData;
import org.junit.jupiter.api.Test;

import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwkKeyRegistrarTest {

    @Test
    void persistedPublicKeyCanBeReloadedByTheCache() {
        RsaKeyPairFactory factory = new RsaKeyPairFactory("kid-1", "");
        factory.init();
        AtomicReference<JwkData> stored = new AtomicReference<>();
        JwkRepository repository = mock(JwkRepository.class);
        doAnswer(invocation -> {
            stored.set(invocation.getArgument(0));
            return stored.get();
        }).when(repository).save(any());
        when(repository.findByKid("kid-1"))
                .thenAnswer(invocation -> Optional.ofNullable(stored.get()));

        new JwkKeyRegistrar(factory, repository).registerCurrentKey();

        verify(repository).save(any());
        assertNotNull(stored.get());
        assertEquals("kid-1", stored.get().kid());

        PublicKey reloaded = new CaffeineJwkCache(repository, 60_000, 10).get("kid-1");
        assertEquals(((RSAPublicKey) factory.publicKey()).getModulus(),
                ((RSAPublicKey) reloaded).getModulus());
    }
}
