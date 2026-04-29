package com.disasterresponse.service;

/**
 * Result of attempting to deliver a notification.
 */
public record NotificationDispatchResult(boolean delivered, String message) {
}
