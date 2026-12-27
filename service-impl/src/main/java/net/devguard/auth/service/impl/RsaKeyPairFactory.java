package net.devguard.auth.service.impl;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;

/**
 * Owns the RSA key pair used to sign and verify JWTs.
 *
 * The private key never leaves this component. The public key is exposed
 * through {@link JwkServiceImpl} and resolved through {@link CaffeineJwkCache}.
 */
@Component
@Slf4j
public class RsaKeyPairFactory {

    private final String keyId;
    private final String privateKeyPem;

    private KeyPair keyPair;

    public RsaKeyPairFactory(
            @Value("${jwt.key-id:devguard-auth-2026-01}") String keyId,
            @Value("${jwt.private-key-pem:}") String privateKeyPem) {
        this.keyId = keyId;
        this.privateKeyPem = privateKeyPem;
    }

    @PostConstruct
    public void init() {
        try {
            if (privateKeyPem == null || privateKeyPem.isBlank()) {
                KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
                generator.initialize(2048);
                this.keyPair = generator.generateKeyPair();
                log.info("Generated ephemeral RSA key pair for kid {}", keyId);
                return;
            }

            String cleaned = privateKeyPem
                    .replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    // tolerate literal \n / \r typed into env files
                    .replace("\\n", "")
                    .replace("\\r", "")
                    .replaceAll("\\s", "");
            byte[] der = Base64.getDecoder().decode(cleaned);
            PrivateKey privateKey = KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(der));

            if (!(privateKey instanceof RSAPrivateCrtKey crt)) {
                throw new IllegalStateException("Configured RSA private key must be a PKCS#8 CRT key");
            }

            RSAPublicKeySpec publicSpec =
                    new RSAPublicKeySpec(crt.getModulus(), crt.getPublicExponent());
            PublicKey publicKey = KeyFactory.getInstance("RSA").generatePublic(publicSpec);
            this.keyPair = new KeyPair(publicKey, privateKey);
            log.info("Loaded configured RSA key pair for kid {}", keyId);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to initialize RSA signing key", e);
        }
    }

    public String keyId() {
        return keyId;
    }

    public PrivateKey privateKey() {
        return keyPair.getPrivate();
    }

    public PublicKey publicKey() {
        return keyPair.getPublic();
    }
}
