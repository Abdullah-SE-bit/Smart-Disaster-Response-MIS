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

    public void notifyTemporaryPassword(String email, String username, String tempPassword) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            throw new IllegalStateException("Email delivery is not configured. Start the local SMTP capture server or configure spring.mail.* before creating user accounts.");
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
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to send the welcome email for the new account.", ex);
        }
    }
}
