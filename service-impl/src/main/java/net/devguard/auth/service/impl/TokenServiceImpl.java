package net.devguard.auth.service.impl;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.extern.slf4j.Slf4j;
import net.devguard.auth.infra.AuthTokens;
import net.devguard.auth.infra.Role;
import net.devguard.auth.infra.User;
import net.devguard.auth.infra.exception.InvalidTokenException;
import net.devguard.auth.infra.exception.TokenExpiredException;
import net.devguard.auth.service.api.TokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.PublicKey;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RS256 JWT token service.
 *
 * Signing uses the private key held by {@link RsaKeyPairFactory}.
 * Verification resolves the public key by {@code kid} through the single
 * Caffeine cache {@link CaffeineJwkCache}. There is no token blacklist:
 * a logged-out access token simply expires naturally.
 */
@Service
@Slf4j
public class TokenServiceImpl implements TokenService {

    private static final Pattern KID_PATTERN = Pattern.compile("\"kid\"\\s*:\\s*\"([^\"]+)\"");

    private final RsaKeyPairFactory keyFactory;
    private final CaffeineJwkCache jwkCache;
    private final long jwtExpiration;
    private final long refreshExpiration;

    public TokenServiceImpl(RsaKeyPairFactory keyFactory,
                            CaffeineJwkCache jwkCache,
                            @Value("${jwt.expiration:86400000}") long jwtExpiration,
                            @Value("${jwt.refresh-expiration:604800000}") long refreshExpiration) {
        this.keyFactory = keyFactory;
        this.jwkCache = jwkCache;
        this.jwtExpiration = jwtExpiration;
        this.refreshExpiration = refreshExpiration;
    }

    @Override
    public AuthTokens generateTokens(User user) {
        String accessToken = generateAccessToken(user);
        String refreshToken = generateRefreshToken(user.getId());

        return AuthTokens.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtExpiration)
                .refreshExpiresIn(refreshExpiration)
                .build();
    }

    @Override
    public User validateAccessToken(String token) {
        Claims claims = parseClaims(token, "ACCESS");

        return User.builder()
                .id(claims.get("userId", Long.class))
                .email(claims.get("email", String.class))
                .username(claims.get("username", String.class))
                .role(Role.valueOf(claims.get("role", String.class)))
                .enabled(claims.get("enabled", Boolean.class))
                .build();
    }

    @Override
    public Long validateRefreshToken(String token) {
        Claims claims = parseClaims(token, "REFRESH");

        String type = claims.get("type", String.class);
        if (!"REFRESH".equals(type)) {
            throw new InvalidTokenException("Token is not a refresh token", "REFRESH");
        }

        return claims.get("userId", Long.class);
    }

    @Override
    public String extractTokenFromHeader(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }

    /**
     * Resolves the signing key from the cache and verifies the signature.
     * The first validation of a kid is a cache miss and populates the cache.
     */
    private Claims parseClaims(String token, String tokenType) {
        String kid = extractKid(token, tokenType);

        PublicKey publicKey;
        try {
            publicKey = jwkCache.get(kid);
        } catch (CaffeineJwkCache.UnknownKeyException e) {
            throw new InvalidTokenException("Unknown signing key: " + kid, tokenType);
        }

        try {
            return Jwts.parser()
                    .verifyWith(publicKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            throw new TokenExpiredException(tokenType);
        } catch (JwtException e) {
            throw new InvalidTokenException(
                    "Invalid " + tokenType.toLowerCase() + " token: " + e.getMessage(), tokenType);
        }
    }

    /**
     * Reads the kid from the JWT header without verifying the signature: the
     * public key required for verification is precisely the one selected by
     * this kid. The header is Base64URL-encoded JSON and needs no crypto.
     */
    private String extractKid(String token, String tokenType) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length < 3 || parts[0].isBlank()) {
                throw new InvalidTokenException("Malformed token", tokenType);
            }
            String header = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            Matcher matcher = KID_PATTERN.matcher(header);
            if (!matcher.find()) {
                throw new InvalidTokenException("Missing kid in token header", tokenType);
            }
            return matcher.group(1);
        } catch (InvalidTokenException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new InvalidTokenException(
                    "Invalid " + tokenType.toLowerCase() + " token header: " + e.getMessage(), tokenType);
        }
    }

    private String generateAccessToken(User user) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpiration);

        return Jwts.builder()
                .header().add("kid", keyFactory.keyId()).and()
                .subject(user.getId().toString())
                .claim("userId", user.getId())
                .claim("email", user.getEmail())
                .claim("username", user.getUsername())
                .claim("role", user.getRole().name())
                .claim("enabled", user.isEnabled())
                .claim("type", "ACCESS")
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(keyFactory.privateKey())
                .compact();
    }

    private String generateRefreshToken(Long userId) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + refreshExpiration);

        return Jwts.builder()
                .header().add("kid", keyFactory.keyId()).and()
                .id(UUID.randomUUID().toString())
                .claim("userId", userId)
                .claim("type", "REFRESH")
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(keyFactory.privateKey())
                .compact();
    }
}
