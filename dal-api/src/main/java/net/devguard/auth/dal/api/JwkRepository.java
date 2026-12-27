package net.devguard.auth.dal.api;

import java.util.List;
import java.util.Optional;

/**
 * Repository contract for persisted public JWKs.
 *
 * DAL-API layer: storage-agnostic. Only public key material is represented;
 * the RSA private key is never stored.
 */
public interface JwkRepository {

    /** Insert or update the JWK identified by its kid. */
    JwkData save(JwkData jwk);

    Optional<JwkData> findByKid(String kid);

    /** All known public keys, used to build the JWKS document. */
    List<JwkData> findAll();

    /** Public RSA key in JWK form (base64URL modulus and exponent). */
    record JwkData(String kid, String n, String e) {
    }
}
