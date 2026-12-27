package net.devguard.auth.ws.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.devguard.auth.infra.User;
import net.devguard.auth.service.api.AuthService;
import net.devguard.auth.ws.rest.dto.AuthResponse;
import net.devguard.auth.ws.rest.dto.ChangeRoleRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Admin-only user management.
 *
 * Replaces the old (insecure) role choice at registration: only an ADMIN can
 * promote another account, via a separate authenticated endpoint.
 */
@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin API", description = "User management restricted to ADMIN")
public class AdminController {

    private final AuthService authService;

    @PatchMapping("/{id}/role")
    @Operation(summary = "Change a user's role", security = @SecurityRequirement(name = "bearerAuth"))
    public AuthResponse changeRole(@PathVariable Long id,
                                   @Valid @RequestBody ChangeRoleRequest request) {
        User user = authService.changeUserRole(id, request.role());
        return AuthResponse.fromUser(user);
    }
}
