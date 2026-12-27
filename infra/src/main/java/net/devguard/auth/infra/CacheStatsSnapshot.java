package net.devguard.auth.infra;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Framework-neutral view of the JWK cache statistics.
 *
 * Keeps Caffeine types out of service-api and ws-rest.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CacheStatsSnapshot {

    private long hitCount;
    private long missCount;
    private double hitRate;
    private long loadCount;
    private long evictionCount;
    private long estimatedSize;
}
