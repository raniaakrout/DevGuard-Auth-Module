package net.devguard.auth.service.impl;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import lombok.extern.slf4j.Slf4j;
import net.devguard.auth.dal.api.JwkRepository;
import net.devguard.auth.dal.api.JwkRepository.JwkData;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * The only Caffeine cache of the module: kid -> RSA public key.
 *
 * It is a read-through cache in front of the database: a miss loads the JWK
 * from {@link JwkRepository}, a hit avoids the database round trip entirely.
 * Statistics are recorded so the admin endpoint can expose hits and misses.
 */
@Component
@Slf4j
public class CaffeineJwkCache {

    private final JwkRepository jwkRepository;
    private final LoadingCache<String, PublicKey> cache;

    public CaffeineJwkCache(
            JwkRepository jwkRepository,
            @Value("${jwt.jwk-cache.expire-after-write:7200000}") long expireAfterWriteMillis,
            @Value("${jwt.jwk-cache.maximum-size:50}") long maximumSize) {
        this.jwkRepository = jwkRepository;
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(expireAfterWriteMillis, TimeUnit.MILLISECONDS)
                .maximumSize(maximumSize)
                .recordStats()
                .build(this::loadKey);
    }

    private PublicKey loadKey(String kid) {
        JwkData jwk = jwkRepository.findByKid(kid)
                .orElseThrow(() -> new UnknownKeyException("Unknown JWK kid: " + kid));
        log.debug("Loaded public key for kid {} from the database", kid);

        try {
            BigInteger modulus = new BigInteger(1, Base64.getUrlDecoder().decode(jwk.n()));
            BigInteger exponent = new BigInteger(1, Base64.getUrlDecoder().decode(jwk.e()));
            return KeyFactory.getInstance("RSA")
                    .generatePublic(new RSAPublicKeySpec(modulus, exponent));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new UnknownKeyException("Invalid JWK stored for kid: " + kid, e);
        }
    }

    public PublicKey get(String kid) {
        return cache.get(kid);
    }

    public CacheStats stats() {
        return cache.stats();
    }

    public long estimatedSize() {
        return cache.estimatedSize();
    }

    public void clear() {
        cache.invalidateAll();
    }

    /** Internal signal that no public key is stored for the requested kid. */
    static class UnknownKeyException extends RuntimeException {
        UnknownKeyException(String message) {
            super(message);
        }

        UnknownKeyException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
