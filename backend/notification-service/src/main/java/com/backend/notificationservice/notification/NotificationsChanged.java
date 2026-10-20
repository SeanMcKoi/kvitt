package com.backend.notificationservice.notification;

// Published (in-process) whenever a user's notifications change.
public record NotificationsChanged(Long userId) {
}
