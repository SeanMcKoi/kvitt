package com.backend.notificationservice.notification;

 // notification-service's own topic: "user X's notifications changed", broadcast to every
 // notification-service instance so whichever one holds the user's SSE stream can push it.
public final class NotificationChangeTopics {

    public static final String NOTIFICATION_CHANGES = "notification-changes";

    private NotificationChangeTopics() {
    }
}
