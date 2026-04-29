package com.disasterresponse.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Application notifications and secure onboarding email delivery.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${app.mail.from:no-reply@drdb.local}")
    private String fromAddress;

    public void notifyApprover(String requestType, Long requestId) {
        log.info("NOTIFY approver: new {} request #{} awaits review", requestType, requestId);
    }

    public void notifyRequester(Long requestedBy, String decision) {
        log.info("NOTIFY user #{}: your approval request was {}", requestedBy, decision);
    }

    public NotificationDispatchResult notifyTemporaryPassword(String email, String username, String tempPassword) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.warn("SMTP is not configured. Temporary password for '{}' must be delivered manually.", username);
            return new NotificationDispatchResult(
                    false,
                    "Welcome email was not sent because SMTP is not configured. Share the temporary password with the user securely."
            );
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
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
            log.info("Welcome email sent to {}", email);
            return new NotificationDispatchResult(true, "A welcome email has been sent to the user.");
        } catch (Exception ex) {
            log.warn("Unable to send welcome email to {}. Temporary password must be delivered manually.", email, ex);
            return new NotificationDispatchResult(
                    false,
                    "The welcome email could not be sent. Share the temporary password with the user securely."
            );
        }
    }
}
