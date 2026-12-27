package net.devguard.auth.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devguard.auth.dal.api.PasswordResetTokenRepository;
import net.devguard.auth.dal.api.RefreshTokenRepository;
import net.devguard.auth.dal.api.UserRepository;
import net.devguard.auth.infra.*;
import net.devguard.auth.infra.exception.*;
import net.devguard.auth.service.api.AuthService;
import net.devguard.auth.service.api.NotificationService;
import net.devguard.auth.service.api.TokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Authentication service implementation.
 *
 * Service-Impl layer - contains business logic for authentication.
 * Uses UserRepository and RefreshTokenRepository through their interfaces.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AuthServiceImpl implements AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final TokenService tokenService;
    private final NotificationService notificationService;
    private final GoogleIdentityService googleIdentityService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Value("${app.frontend-url:http://100.79.192.55:4201}")
    private String frontendUrl;

    @Override
    public User register(RegisterRequest request) {
        log.info("Registering new user with email: {}", request.getEmail());

        // Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("email", request.getEmail());
        }

        // Check if username already exists
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UserAlreadyExistsException("username", request.getUsername());
        }

        // Create user
        User user = User.builder()
                .email(request.getEmail())
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                // Role is never accepted from the caller: self-registration is always USER.
                .role(Role.USER)
                .authProvider(AuthProvider.LOCAL)
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        User savedUser = userRepository.save(user);
        log.info("User registered successfully with ID: {}", savedUser.getId());

        return savedUser;
    }

    @Override
    public AuthTokens login(LoginRequest request) {
        log.info("Login attempt for: {}", request.getEmailOrUsername());

        // Find user by email or username
        User user = userRepository.findByEmailOrUsername(request.getEmailOrUsername())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid credentials"));

        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Invalid credentials");
        }

        // Check if user is enabled
        if (!user.isEnabled()) {
            throw new InvalidCredentialsException("Account is disabled");
        }

        // Generate tokens
        AuthTokens tokens = tokenService.generateTokens(user);

        // Store refresh token in database
        storeRefreshToken(tokens.getRefreshToken(), user.getId());

        log.info("User logged in successfully: {}", user.getUsername());
        return tokens;
    }

    @Override
    public AuthTokens refreshToken(RefreshTokenRequest request) {
        log.debug("Refreshing token");

        // Validate refresh token
        Long userId = tokenService.validateRefreshToken(request.getRefreshToken());

        // Check if refresh token exists in database and is valid
        var storedToken = refreshTokenRepository.findByToken(request.getRefreshToken())
                .orElseThrow(() -> new InvalidTokenException("Refresh token not found", "REFRESH"));

        if (!storedToken.isValid()) {
            throw new InvalidTokenException("Refresh token is expired or revoked", "REFRESH");
        }

        // Get user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("id", userId.toString()));

        // Generate new tokens
        AuthTokens tokens = tokenService.generateTokens(user);

        // Revoke old refresh token
        refreshTokenRepository.deleteByToken(request.getRefreshToken());

        // Store new refresh token
        storeRefreshToken(tokens.getRefreshToken(), user.getId());

        log.info("Token refreshed for user: {}", user.getUsername());
        return tokens;
    }

    @Override
    public void logout(Long userId) {
        log.info("Logging out user {}", userId);

        // No server-side token blacklist: the token was already verified by the
        // authentication filter, so only the refresh tokens are revoked. The
        // access token simply expires naturally.
        refreshTokenRepository.deleteByUserId(userId);

        log.info("Refresh tokens revoked for user {} on logout", userId);
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("email", email));
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("username", username));
    }

    @Override
    public void setUserEnabled(Long userId, boolean enabled) {
        User user = getUserById(userId);
        user.setEnabled(enabled);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
        log.info("User {} enabled status set to: {}", userId, enabled);
    }

    @Override
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = getUserById(userId);

        // Verify current password
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new InvalidCredentialsException("Current password is incorrect");
        }

        // Update password
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        // Revoke all refresh tokens for this user
        refreshTokenRepository.deleteByUserId(userId);

        log.info("Password changed for user: {}", userId);
    }

    @Override
    public void deleteUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }

        // Delete refresh tokens first
        refreshTokenRepository.deleteByUserId(userId);

        // Delete user
        userRepository.deleteById(userId);

        log.info("User deleted: {}", userId);
    }

    @Override
    public User changeUserRole(Long userId, Role role) {
        if (role == null) {
            throw new AuthException("Role is required", "ROLE_REQUIRED");
        }
        User user = getUserById(userId);
        user.setRole(role);
        user.setUpdatedAt(LocalDateTime.now());
        User saved = userRepository.save(user);
        log.info("Role of user {} changed to {}", userId, role);
        return saved;
    }

    @Override
    public void requestPasswordReset(String email) {
        // Same answer whether the account exists or not: no account enumeration.
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !user.isEnabled()) {
            log.info("Password reset requested for an unknown or disabled account");
            return;
        }

        // A new request invalidates any older outstanding token.
        passwordResetTokenRepository.deleteByUserId(user.getId());

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .userId(user.getId())
                .tokenHash(hashToken(rawToken))
                .expiresAt(LocalDateTime.now().plusMinutes(30))
                .used(false)
                .createdAt(LocalDateTime.now())
                .build();
        passwordResetTokenRepository.save(resetToken);

        String link = frontendUrl.replaceAll("/$", "") + "/reset-password?token=" + rawToken;
        notificationService.sendPasswordResetEmail(user.getEmail(), link);
        log.info("Password reset requested for user {}", user.getId());
    }

    @Override
    public void resetPassword(String token, String newPassword) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(hashToken(token))
                .orElseThrow(() -> new InvalidTokenException("Invalid password reset token", "RESET"));

        if (resetToken.isUsed() || resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new InvalidTokenException("Password reset token is expired or already used", "RESET");
        }

        User user = getUserById(resetToken.getUserId());
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        // Changing a password revokes every existing session.
        refreshTokenRepository.deleteByUserId(user.getId());
        log.info("Password reset completed for user {}", user.getId());
    }

    @Override
    public AuthTokens loginWithGoogle(String code) {
        GoogleIdentityService.GoogleIdentity identity = googleIdentityService.verify(code);

        User user = userRepository.findByEmail(identity.email()).orElse(null);
        if (user == null) {
            user = User.builder()
                    .email(identity.email())
                    .username(uniqueUsername(identity.email()))
                    // Unusable password: this account authenticates through Google only.
                    .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                    .role(Role.USER)
                    .authProvider(AuthProvider.GOOGLE)
                    .googleSub(identity.sub())
                    .enabled(true)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            user = userRepository.save(user);
            log.info("Created GOOGLE user {}", user.getId());
        } else {
            if (!user.isEnabled()) {
                throw new InvalidCredentialsException("Account is disabled");
            }
            user.setAuthProvider(AuthProvider.GOOGLE);
            user.setGoogleSub(identity.sub());
            user.setUpdatedAt(LocalDateTime.now());
            user = userRepository.save(user);
        }

        // The JWT is ours, signed with our key, so AMI 1 keeps validating via our JWKS.
        AuthTokens tokens = tokenService.generateTokens(user);
        storeRefreshToken(tokens.getRefreshToken(), user.getId());
        return tokens;
    }

    private String uniqueUsername(String email) {
        String localPart = email.substring(0, email.indexOf('@'))
                .replaceAll("[^a-zA-Z0-9._-]", "");
        if (localPart.length() < 3) {
            localPart = "user";
        }
        String candidate = localPart;
        int suffix = 1;
        while (userRepository.existsByUsername(candidate)) {
            candidate = localPart + suffix++;
        }
        return candidate;
    }

    private static String hashToken(String rawToken) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    private void storeRefreshToken(String token, Long userId) {
        LocalDateTime expiresAt = LocalDateTime.now()
                .plusSeconds(604800); // 7 days

        var tokenData = RefreshTokenRepository.RefreshTokenData.create(token, userId, expiresAt);
        refreshTokenRepository.save(tokenData);
    }
}
