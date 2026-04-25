package com.disasterresponse.service;

import org.springframework.stereotype.Service;

/**
 * In-system notification service.
 * For this project phase: logs notifications to console.
 * Future: integrate WebSocket push or email notifications.
 */
@Service
public class NotificationService {

    public void notifyApprover(String requestType, Long requestId) {
        // TODO: look up users with the approver role for requestType and notify them
        System.out.printf("NOTIFY approver: New %s request #%d awaits review%n", requestType, requestId);
    }

    public void notifyRequester(Long requestedBy, String decision) {
        // TODO: notify the user that their request was APPROVED or REJECTED
        System.out.printf("NOTIFY user #%d: Your approval request was %s%n", requestedBy, decision);
    }
}
