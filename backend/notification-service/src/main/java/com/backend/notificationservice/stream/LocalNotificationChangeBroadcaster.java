package com.backend.notificationservice.stream;

import com.backend.notificationservice.notification.NotificationsChanged;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Without Kafka there is a single instance, so changes are pushed to its streams directly.
@Component
@Profile("!kafka")
public class LocalNotificationChangeBroadcaster {

    private final NotificationStreams notificationStreams;

    public LocalNotificationChangeBroadcaster(NotificationStreams notificationStreams) {
        this.notificationStreams = notificationStreams;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void push(NotificationsChanged change) {
        notificationStreams.notifyUser(change.userId());
    }
}
