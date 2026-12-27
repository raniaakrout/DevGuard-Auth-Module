package net.devguard.auth.service.api;

import net.devguard.auth.infra.*;

/**
 * Authentication service interface.
 *
 * Service-API layer - published facade for authentication operations.
 * Other modules should depend on this interface, not the implementation.
 */
public interface AuthService {

    /**
     * Register a new user.
     *
     * @param request registration data
     * @return created user (without password)
     * @throws net.devguard.auth.infra.exception.UserAlreadyExistsException if email or username already exists
     */
    User register(RegisterRequest request);

    /**
     * Authenticate a user and generate tokens.
     *
     * @param request login credentials
     * @return access and refresh tokens
     * @throws net.devguard.auth.infra.exception.InvalidCredentialsException if credentials are invalid
     */
    AuthTokens login(LoginRequest request);

    /**
     * Refresh access token using a refresh token.
     *
     * @param request refresh token
     * @return new access and refresh tokens
     * @throws net.devguard.auth.infra.exception.InvalidTokenException if refresh token is invalid
     * @throws net.devguard.auth.infra.exception.TokenExpiredException if refresh token is expired
     */
    AuthTokens refreshToken(RefreshTokenRequest request);

    /**
     * Logout user by revoking every refresh token they own.
     *
     * The access token is not touched: it was already verified by the
     * authentication filter and simply expires naturally.
     *
     * @param userId id of the already authenticated user
     */
    void logout(Long userId);

    /**
     * Get user by ID.
     *
     * @param userId user ID
     * @return user
     * @throws net.devguard.auth.infra.exception.UserNotFoundException if user not found
     */
    User getUserById(Long userId);

    /**
     * Get user by email.
     *
     * @param email user email
     * @return user
     * @throws net.devguard.auth.infra.exception.UserNotFoundException if user not found
     */
    User getUserByEmail(String email);

    /**
     * Get user by username.
     *
     * @param username username
     * @return user
     * @throws net.devguard.auth.infra.exception.UserNotFoundException if user not found
     */
    User getUserByUsername(String username);

    /**
     * Enable or disable a user account.
     *
     * @param userId user ID
     * @param enabled enabled status
     * @throws net.devguard.auth.infra.exception.UserNotFoundException if user not found
     */
    void setUserEnabled(Long userId, boolean enabled);

    /**
     * Change user password.
     *
     * @param userId user ID
     * @param currentPassword current password for verification
     * @param newPassword new password
     * @throws net.devguard.auth.infra.exception.InvalidCredentialsException if current password is wrong
     * @throws net.devguard.auth.infra.exception.UserNotFoundException if user not found
     */
    void changePassword(Long userId, String currentPassword, String newPassword);

    /**
     * Delete user account.
     *
     * @param userId user ID
     * @throws net.devguard.auth.infra.exception.UserNotFoundException if user not found
     */
    void deleteUser(Long userId);

    /**
     * Change a user's role. Reserved for ADMIN callers (enforced in ws-rest).
     * Registration can never set a role.
     */
    User changeUserRole(Long userId, Role role);

    /**
     * Start a password reset. Always returns normally, even for unknown emails,
     * so the API cannot be used to enumerate accounts.
     *
     * @param email account email
     */
    void requestPasswordReset(String email);

    /**
     * Finish a password reset with a single-use, non-expired token.
     * Revokes all refresh tokens of the user.
     */
    void resetPassword(String token, String newPassword);

    /**
     * Authenticate with a Google authorization code and issue OUR OWN JWTs.
     *
     * @param code authorization code returned by Google to the front callback
     * @return access and refresh tokens signed by auth_guard
     */
    AuthTokens loginWithGoogle(String code);
}
