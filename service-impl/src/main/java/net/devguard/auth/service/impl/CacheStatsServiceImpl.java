package net.devguard.auth.service.impl;

import com.github.benmanes.caffeine.cache.stats.CacheStats;
import lombok.RequiredArgsConstructor;
import net.devguard.auth.infra.CacheStatsSnapshot;
import net.devguard.auth.service.api.CacheStatsService;
import org.springframework.stereotype.Service;

/**
 * Converts Caffeine statistics into a framework-neutral DTO.
 */
@Service
@RequiredArgsConstructor
public class CacheStatsServiceImpl implements CacheStatsService {

    private final CaffeineJwkCache cache;

    @Override
    public CacheStatsSnapshot snapshot() {
        CacheStats stats = cache.stats();
        return CacheStatsSnapshot.builder()
                .hitCount(stats.hitCount())
                .missCount(stats.missCount())
                .hitRate(stats.hitRate())
                .loadCount(stats.loadCount())
                .evictionCount(stats.evictionCount())
                .estimatedSize(cache.estimatedSize())
                .build();
    }

    @Override
    public void clear() {
        cache.clear();
    }
}
