package net.devguard.auth.ws.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devguard.auth.infra.*;
import net.devguard.auth.infra.exception.InvalidTokenException;
import net.devguard.auth.service.api.AuthService;
import net.devguard.auth.service.api.GoogleAuthService;
import net.devguard.auth.service.api.GoogleConfig;
import net.devguard.auth.ws.rest.dto.AuthResponse;
import net.devguard.auth.ws.rest.dto.ChangePasswordRequest;
import net.devguard.auth.ws.rest.dto.ForgotPasswordRequest;
import net.devguard.auth.ws.rest.dto.GoogleLoginRequest;
import net.devguard.auth.ws.rest.dto.ResetPasswordRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for authentication endpoints.
 *
 * WS-REST layer - exposes business services as REST APIs.
 * Depends on: service-api (AuthService)
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication API", description = "REST API for user authentication")
public class AuthController {

    private final AuthService authService;
    private final GoogleAuthService googleAuthService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        log.info("REST: Registering user with email: {}", request.getEmail());
        User user = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(AuthResponse.fromUser(user));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and get tokens")
    public ResponseEntity<AuthTokens> login(@Valid @RequestBody LoginRequest request) {
        log.info("REST: Login attempt for: {}", request.getEmailOrUsername());
        AuthTokens tokens = authService.login(request);
        return ResponseEntity.ok(tokens);
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Send a password reset link (always accepted)")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        log.info("REST: Password reset requested");
        authService.requestPasswordReset(request.email());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Set a new password with a single-use token")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        log.info("REST: Resetting password");
        authService.resetPassword(request.token(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/oauth2/google/config")
    @Operation(summary = "Public Google sign-in configuration (no secret)")
    public ResponseEntity<GoogleConfig> googleConfig() {
        return ResponseEntity.ok(googleAuthService.config());
    }

    @PostMapping("/oauth2/google")
    @Operation(summary = "Exchange a Google authorization code for auth_guard tokens")
    public ResponseEntity<AuthTokens> googleLogin(@Valid @RequestBody GoogleLoginRequest request) {
        log.info("REST: Google sign-in attempt");
        return ResponseEntity.ok(authService.loginWithGoogle(request.code()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token")
    public ResponseEntity<AuthTokens> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        log.debug("REST: Refreshing token");
        AuthTokens tokens = authService.refreshToken(request);
        return ResponseEntity.ok(tokens);
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout user", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> logout(@AuthenticationPrincipal User user) {
        log.info("REST: Logging out user");
        authService.logout(currentUser(user).getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user info", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<AuthResponse> getCurrentUser(@AuthenticationPrincipal User user) {
        log.debug("REST: Getting current user");
        return ResponseEntity.ok(AuthResponse.fromUser(currentUser(user)));
    }

    @PutMapping("/password")
    @Operation(summary = "Change password", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ChangePasswordRequest request) {
        log.info("REST: Changing password");
        authService.changePassword(currentUser(user).getId(), request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/account")
    @Operation(summary = "Delete user account", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal User user) {
        log.info("REST: Deleting account");
        authService.deleteUser(currentUser(user).getId());
        return ResponseEntity.noContent().build();
    }

    /**
     * The token is verified once, by {@code JwtAuthenticationFilter}, which
     * puts the resulting user in the security context. Controllers reuse it
     * instead of parsing the Authorization header a second time.
     */
    private User currentUser(User user) {
        if (user == null) {
            throw new InvalidTokenException("No authenticated user", "ACCESS");
        }
        return user;
    }
}
