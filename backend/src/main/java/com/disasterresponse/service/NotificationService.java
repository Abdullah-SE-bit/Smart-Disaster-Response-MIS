package com.disasterresponse.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Locale;

/**
 * Application notifications and secure onboarding email delivery.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.mail.from:no-reply@drdb.local}")
    private String fromAddress;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.port:0}")
    private int mailPort;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    public void notifyApprover(String requestType, Long requestId) {
        log.info("NOTIFY approver: new {} request #{} awaits review", requestType, requestId);
    }

    public void notifyRequester(Long requestedBy, String decision) {
        log.info("NOTIFY user #{}: your approval request was {}", requestedBy, decision);
    }

    public NotificationResult notifyTemporaryPassword(String email, String username, String tempPassword) {
        if (!mailEnabled) {
            log.info("SMTP delivery is disabled. Temporary password for {} must be shared manually.", email);
            return new NotificationResult(
                    false,
                    "SMTP delivery is disabled. Share this temporary password manually with the user: " + tempPassword
            );
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            throw new IllegalStateException(
                    "Email delivery is not configured. Start the local SMTP capture server or configure spring.mail.* before creating user accounts."
            );
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(resolveFromAddress());
        message.setTo(email);
        message.setSubject("Welcome to Smart Disaster Response MIS");
        message.setText("""
                Hello %s,

                Your Smart Disaster Response MIS account has been created.
                Username: %s
                Temporary Password: %s

                Please sign in and change this temporary password promptly.
                """.formatted(username, username, tempPassword));

        try {
            mailSender.send(message);
            String smtpTarget = StringUtils.hasText(mailHost) ? mailHost.trim() + ":" + mailPort : "default SMTP transport";
            log.info("Welcome email sent to {} via {}", email, smtpTarget);
            return buildNotificationResult(email);
        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Unable to send the welcome email for the new account using SMTP host " + mailHost + ".",
                    ex
            );
        }
    }

    private NotificationResult buildNotificationResult(String email) {
        if (isLocalCaptureMailbox()) {
            return new NotificationResult(
                    true,
                    "Welcome email was captured by the local dev inbox at http://localhost:1080. Configure Gmail SMTP in local.properties to deliver to " + email + "."
            );
        }

        return new NotificationResult(true, "A welcome email has been sent to " + email + ".");
    }

    private String resolveFromAddress() {
        if (StringUtils.hasText(mailUsername) && (!StringUtils.hasText(fromAddress) || fromAddress.endsWith("@drdb.local"))) {
            return mailUsername.trim();
        }
        return fromAddress.trim();
    }

    private boolean isLocalCaptureMailbox() {
        if (!StringUtils.hasText(mailHost)) {
            return false;
        }

        String normalizedHost = mailHost.trim().toLowerCase(Locale.ROOT);
        return mailPort == 1025
                && ("localhost".equals(normalizedHost)
                || "127.0.0.1".equals(normalizedHost)
                || "::1".equals(normalizedHost));
    }

    public record NotificationResult(boolean delivered, String onboardingMessage) {}
}
