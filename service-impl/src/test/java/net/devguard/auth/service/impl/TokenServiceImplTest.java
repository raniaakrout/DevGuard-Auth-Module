package net.devguard.auth.service.impl;

import io.jsonwebtoken.Jwts;
import net.devguard.auth.infra.AuthTokens;
import net.devguard.auth.infra.Role;
import net.devguard.auth.infra.User;
import net.devguard.auth.infra.exception.InvalidTokenException;
import net.devguard.auth.infra.exception.TokenExpiredException;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenServiceImplTest {

    private RsaKeyPairFactory factory(String kid) {
        RsaKeyPairFactory factory = new RsaKeyPairFactory(kid, "");
        factory.init();
        return factory;
    }

    private TokenServiceImpl service(RsaKeyPairFactory factory, CaffeineJwkCache cache) {
        return new TokenServiceImpl(factory, cache, 3_600_000, 86_400_000);
    }

    private User user() {
        return User.builder()
                .id(7L)
                .email("alice@devguard.test")
                .username("alice")
                .role(Role.USER)
                .enabled(true)
                .build();
    }

    @Test
    void generatedAccessTokenIsVerifiedThroughCache() {
        RsaKeyPairFactory factory = factory("kid-1");
        CaffeineJwkCache cache = new CaffeineJwkCache(JwkFixtures.repositoryFor(factory), 60_000, 10);
        TokenServiceImpl service = service(factory, cache);

        AuthTokens tokens = service.generateTokens(user());
        User resolved = service.validateAccessToken(tokens.getAccessToken());

        assertEquals(7L, resolved.getId());
        assertEquals("alice", resolved.getUsername());
        assertEquals(Role.USER, resolved.getRole());
        assertTrue(cache.stats().hitCount() + cache.stats().missCount() >= 1);
    }

    @Test
    void refreshTokenResolvesUserId() {
        RsaKeyPairFactory factory = factory("kid-1");
        CaffeineJwkCache cache = new CaffeineJwkCache(JwkFixtures.repositoryFor(factory), 60_000, 10);
        TokenServiceImpl service = service(factory, cache);

        AuthTokens tokens = service.generateTokens(user());

        assertEquals(7L, service.validateRefreshToken(tokens.getRefreshToken()));
    }

    @Test
    void tamperedTokenIsRejected() {
        RsaKeyPairFactory factory = factory("kid-1");
        CaffeineJwkCache cache = new CaffeineJwkCache(JwkFixtures.repositoryFor(factory), 60_000, 10);
        TokenServiceImpl service = service(factory, cache);
        String token = service.generateTokens(user()).getAccessToken();
        String tampered = token.substring(0, token.length() - 3) + "xxx";

        assertThrows(InvalidTokenException.class, () -> service.validateAccessToken(tampered));
    }

    @Test
    void unknownKidIsRejected() {
        RsaKeyPairFactory own = factory("kid-own");
        RsaKeyPairFactory other = factory("kid-other");
        CaffeineJwkCache cache = new CaffeineJwkCache(JwkFixtures.repositoryFor(own), 60_000, 10);
        TokenServiceImpl service = service(own, cache);

        String foreignToken = Jwts.builder()
                .header().add("kid", "kid-other").and()
                .subject("7")
                .claim("userId", 7L)
                .claim("type", "ACCESS")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(other.privateKey())
                .compact();

        assertThrows(InvalidTokenException.class, () -> service.validateAccessToken(foreignToken));
    }

    @Test
    void expiredTokenIsReported() {
        RsaKeyPairFactory factory = factory("kid-1");
        CaffeineJwkCache cache = new CaffeineJwkCache(JwkFixtures.repositoryFor(factory), 60_000, 10);
        TokenServiceImpl service = service(factory, cache);

        String expired = Jwts.builder()
                .header().add("kid", "kid-1").and()
                .claim("userId", 7L)
                .claim("type", "ACCESS")
                .issuedAt(new Date(System.currentTimeMillis() - 10_000))
                .expiration(new Date(System.currentTimeMillis() - 5_000))
                .signWith(factory.privateKey())
                .compact();

        assertThrows(TokenExpiredException.class, () -> service.validateAccessToken(expired));
    }
}
