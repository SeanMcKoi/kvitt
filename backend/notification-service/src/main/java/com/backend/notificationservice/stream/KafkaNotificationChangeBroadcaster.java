package com.backend.notificationservice.stream;

import com.backend.notificationservice.notification.NotificationChangeTopics;
import com.backend.notificationservice.notification.NotificationsChanged;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@Profile("kafka")
public class KafkaNotificationChangeBroadcaster {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final NotificationStreams notificationStreams;

    public KafkaNotificationChangeBroadcaster(
            KafkaTemplate<String, String> kafkaTemplate,
            NotificationStreams notificationStreams
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.notificationStreams = notificationStreams;
    }

    // After commit, so a browser that reloads on the push sees the change
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void broadcast(NotificationsChanged change) {
        String userId = String.valueOf(change.userId());

        kafkaTemplate
                .send(NotificationChangeTopics.NOTIFICATION_CHANGES, userId, userId)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        log.warn("Could not broadcast notification change for user #{}", userId, exception);
                    }
                });
    }

    // A group per instance, so every instance receives every change
    @KafkaListener(
            topics = NotificationChangeTopics.NOTIFICATION_CHANGES,
            groupId = "notification-push-${random.uuid}",
            properties = {
                    "auto.offset.reset=latest",
                    "value.deserializer=org.apache.kafka.common.serialization.StringDeserializer"
            }
    )
    public void push(String userId) {
        notificationStreams.notifyUser(Long.valueOf(userId));
    }
}
