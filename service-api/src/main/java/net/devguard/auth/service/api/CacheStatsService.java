package net.devguard.auth.service.api;

import net.devguard.auth.infra.CacheStatsSnapshot;

/**
 * Published contract for observing the JWK cache.
 *
 * The cache itself stays inside service-impl; only a neutral snapshot crosses
 * the boundary.
 */
public interface CacheStatsService {

    /**
     * @return current hit/miss/load counters
     */
    CacheStatsSnapshot snapshot();

    /**
     * Clears the JWK cache, mainly useful for demos and tests.
     */
    void clear();
}
