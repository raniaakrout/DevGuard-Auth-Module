package net.devguard.auth.service.impl;

import net.devguard.auth.dal.api.JwkRepository;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CaffeineJwkCacheTest {

    private RsaKeyPairFactory factory() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();

        RsaKeyPairFactory factory = mock(RsaKeyPairFactory.class);
        when(factory.keyId()).thenReturn("kid-1");
        when(factory.publicKey()).thenReturn(pair.getPublic());
        return factory;
    }

    @Test
    void firstLookupLoadsFromDatabaseSecondIsCacheHit() throws Exception {
        RsaKeyPairFactory factory = factory();
        JwkRepository repository = JwkFixtures.repositoryFor(factory);
        CaffeineJwkCache cache = new CaffeineJwkCache(repository, 60_000, 10);

        PublicKey first = cache.get("kid-1");
        PublicKey second = cache.get("kid-1");

        assertNotNull(first);
        assertSame(first, second);
        assertEquals(1, cache.stats().hitCount());
        assertEquals(1, cache.stats().missCount());
        assertEquals(1, cache.stats().loadCount());
        assertEquals(1, cache.estimatedSize());
        verify(repository, times(1)).findByKid("kid-1");
    }

    @Test
    void expiredEntryBecomesMissAgain() throws Exception {
        JwkRepository repository = JwkFixtures.repositoryFor(factory());
        CaffeineJwkCache cache = new CaffeineJwkCache(repository, 20, 10);

        cache.get("kid-1");
        cache.get("kid-1");
        assertEquals(1, cache.stats().hitCount());

        Thread.sleep(60);
        cache.get("kid-1");

        assertEquals(2, cache.stats().missCount());
        verify(repository, times(2)).findByKid("kid-1");
    }

    @Test
    void unknownKidIsNotCached() throws Exception {
        CaffeineJwkCache cache = new CaffeineJwkCache(
                JwkFixtures.repositoryFor(factory()), 60_000, 10);

        assertThrows(CaffeineJwkCache.UnknownKeyException.class, () -> cache.get("unknown"));
        assertEquals(0, cache.estimatedSize());
        assertEquals(1, cache.stats().missCount());
    }

    @Test
    void clearRemovesContentButKeepsCumulativeCounters() throws Exception {
        CaffeineJwkCache cache = new CaffeineJwkCache(
                JwkFixtures.repositoryFor(factory()), 60_000, 10);
        cache.get("kid-1");

        cache.clear();

        assertEquals(0, cache.estimatedSize());
        assertEquals(1, cache.stats().missCount());
    }
}
