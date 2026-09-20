package com.backend.analyticsservice.events;

import com.backend.kvitt.events.KvittTopics;
import com.backend.kvitt.events.ReceiptEvent;
import com.backend.kvitt.events.ReceiptEventTypes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("kafka")
@RequiredArgsConstructor
public class ReceiptEventConsumer {

    private static final String TOPIC = KvittTopics.RECEIPT_EVENTS;

    private final EventReceiver eventReceiver;

    @KafkaListener(topics = TOPIC, groupId = "analytics-service")
    public void handle(ReceiptEvent event) {

        log.info(
                "Received event '{}' with ID: {} for receipt #{}",
                event.getEventType(),
                event.getEventId(),
                event.getReceiptId()
        );

        switch (event.getEventType()) {
            case ReceiptEventTypes.CREATED -> eventReceiver.onReceiptCreated(event);
            case ReceiptEventTypes.UPDATED -> eventReceiver.onReceiptUpdated(event);
            case ReceiptEventTypes.DELETED -> eventReceiver.onReceiptDeleted(event);
            default -> log.warn(
                    "Unknown event type '{}' for event ID: {}",
                    event.getEventType(),
                    event.getEventId()
            );
        }
    }
}
