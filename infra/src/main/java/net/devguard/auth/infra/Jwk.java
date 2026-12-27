package net.devguard.auth.infra;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Public JSON Web Key exposed by the JWKS endpoint.
 *
 * Part of the Infra layer: framework-free DTO shared between service-api
 * and the presentation layer. Private key material is never represented here.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Jwk {

    /** Key identifier carried in the JWT header. */
    private String kid;

    /** Key type, always RSA for this module. */
    @Builder.Default
    private String kty = "RSA";

    /** Signing algorithm, always RS256 for this module. */
    @Builder.Default
    private String alg = "RS256";

    /** Public key usage, always sig for this module. */
    @Builder.Default
    private String use = "sig";

    /** Base64URL-encoded RSA modulus. */
    private String n;

    /** Base64URL-encoded RSA public exponent. */
    private String e;
}
