package net.devguard.auth.service.api;

/**
 * Outbound notification port.
 *
 * The business layer asks this port to deliver a password reset link.
 * The implementation (SMTP, or dev log fallback) lives in service-impl,
 * so no framework leaks into the published contract.
 */
public interface NotificationService {

    /**
     * Send the password reset link to the user.
     *
     * @param email    destination email
     * @param resetLink full link (already contains the raw token)
     */
    void sendPasswordResetEmail(String email, String resetLink);
}
