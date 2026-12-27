package net.devguard.auth.ws.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import net.devguard.auth.infra.JwkSet;
import net.devguard.auth.service.api.JwkService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public JWKS discovery endpoint.
 *
 * Depends only on the published service-api contract.
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "JWKS", description = "Public JSON Web Key Set discovery")
public class JwkController {

    private final JwkService jwkService;

    @Operation(summary = "Get the public JWKS used to verify access tokens")
    @GetMapping("/.well-known/jwks.json")
    public ResponseEntity<JwkSet> jwks() {
        return ResponseEntity.ok(jwkService.jwks());
    }
}
