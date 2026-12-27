package net.devguard.auth.service.api;

import net.devguard.auth.infra.JwkSet;

/**
 * Published contract for exposing the public JSON Web Key Set.
 *
 * Consumed by ws-rest for the discovery endpoint. Implementations own the
 * private signing key and never expose it through this contract.
 */
public interface JwkService {

    /**
     * @return the current public JWKS, safe to publish over HTTP
     */
    JwkSet jwks();
}
