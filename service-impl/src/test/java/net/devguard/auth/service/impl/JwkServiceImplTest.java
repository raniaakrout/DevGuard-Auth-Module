package net.devguard.auth.service.impl;

import net.devguard.auth.infra.Jwk;
import net.devguard.auth.infra.JwkSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwkServiceImplTest {

    @Test
    void jwksContainsOnlyPublicComponents() {
        RsaKeyPairFactory factory = new RsaKeyPairFactory("kid-1", "");
        factory.init();

        JwkSet set = new JwkServiceImpl(JwkFixtures.repositoryFor(factory)).jwks();

        assertEquals(1, set.getKeys().size());
        Jwk jwk = set.getKeys().get(0);
        assertEquals("kid-1", jwk.getKid());
        assertEquals("RSA", jwk.getKty());
        assertEquals("RS256", jwk.getAlg());
        assertEquals("sig", jwk.getUse());
        assertNotNull(jwk.getN());
        assertNotNull(jwk.getE());
        assertThrows(NoSuchFieldException.class, () -> Jwk.class.getDeclaredField("d"));
    }
}
