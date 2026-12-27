package net.devguard.auth.ws.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import net.devguard.auth.infra.CacheStatsSnapshot;
import net.devguard.auth.service.api.CacheStatsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin endpoint exposing JWK cache hit/miss counters.
 *
 * Only the published service-api contract is used; Caffeine types never
 * cross into the web layer.
 */
@RestController
@RequestMapping("/admin/cache/jwk")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "JWK Cache", description = "Observe the Caffeine JWK cache (admin only)")
@SecurityRequirement(name = "bearerAuth")
public class CacheStatsController {

    private final CacheStatsService cacheStatsService;

    @Operation(summary = "Get JWK cache hits, misses and hit rate")
    @GetMapping("/stats")
    public ResponseEntity<CacheStatsSnapshot> stats() {
        return ResponseEntity.ok(cacheStatsService.snapshot());
    }

    @Operation(summary = "Clear the JWK cache")
    @PostMapping("/clear")
    public ResponseEntity<Void> clear() {
        cacheStatsService.clear();
        return ResponseEntity.noContent().build();
    }
}
