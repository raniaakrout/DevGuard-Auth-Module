package net.devguard.auth.service.impl;

import net.devguard.auth.infra.CacheStatsSnapshot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CacheStatsServiceImplTest {

    private CaffeineJwkCache cache() {
        RsaKeyPairFactory factory = new RsaKeyPairFactory("kid-1", "");
        factory.init();
        return new CaffeineJwkCache(JwkFixtures.repositoryFor(factory), 60_000, 10);
    }

    @Test
    void snapshotReflectsHitsAndMisses() {
        CaffeineJwkCache cache = cache();
        CacheStatsServiceImpl service = new CacheStatsServiceImpl(cache);

        cache.get("kid-1");
        cache.get("kid-1");

        CacheStatsSnapshot snapshot = service.snapshot();
        assertEquals(1, snapshot.getHitCount());
        assertEquals(1, snapshot.getMissCount());
        assertEquals(1, snapshot.getLoadCount());
        assertEquals(1, snapshot.getEstimatedSize());
        assertEquals(0.5, snapshot.getHitRate(), 0.001);
    }

    @Test
    void clearEmptiesTheCache() {
        CaffeineJwkCache cache = cache();
        CacheStatsServiceImpl service = new CacheStatsServiceImpl(cache);
        cache.get("kid-1");

        service.clear();

        assertEquals(0, service.snapshot().getEstimatedSize());
    }
}
