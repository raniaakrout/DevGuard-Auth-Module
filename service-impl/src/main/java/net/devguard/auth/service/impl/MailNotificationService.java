package net.devguard.auth.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devguard.auth.service.api.NotificationService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Component;

/**
 * SMTP implementation of the notification port.
 *
 * When no SMTP host is configured, the link is logged instead: this keeps the
 * forgot-password flow testable locally without a mail server.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MailNotificationService implements NotificationService {

    private final ObjectProvider<MailSender> mailSenderProvider;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.username:no-reply@devguard.test}")
    private String from;

    @Override
    public void sendPasswordResetEmail(String email, String resetLink) {
        MailSender sender = mailHost == null || mailHost.isBlank()
                ? null
                : mailSenderProvider.getIfAvailable();

        if (sender == null) {
            log.warn("SMTP not configured - dev fallback reset link for {}: {}", email, resetLink);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("DevGuard - Reset your password");
        message.setText("Use this link within 30 minutes to reset your password:\n" + resetLink);
        sender.send(message);
        log.info("Password reset email sent to {}", email);
    }
}
