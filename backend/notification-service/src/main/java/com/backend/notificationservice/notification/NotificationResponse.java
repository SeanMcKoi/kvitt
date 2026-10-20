package com.backend.notificationservice.notification;

import java.time.Instant;
import java.time.ZoneId;

/**
 * A notification as the frontend sees it. For receipt notifications, scanId identifies the scan
 * in receipt-service, where the frontend loads the draft from (GET /api/receipts/scans/{scanId}).
 */
public record NotificationResponse(
        Long id,
        NotificationType type,
        String title,
        String message,
        String scanId,
        boolean read,
        Instant createdAt
) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getScanId(),
                notification.isRead(),
                // created_at is stored without a zone, in the JVM's zone; send it as an
                // instant so browsers in other time zones show the right time
                notification.getCreatedAt() != null
                        ? notification.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant()
                        : null
        );
    }
}
