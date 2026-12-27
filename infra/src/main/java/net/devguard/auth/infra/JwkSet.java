package net.devguard.auth.infra;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * JWKS document returned by the public discovery endpoint.
 *
 * Contains only public keys; the private signing key never leaves service-impl.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JwkSet {

    @Builder.Default
    private List<Jwk> keys = List.of();
}
