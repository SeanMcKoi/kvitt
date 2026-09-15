package com.backend.analyticsservice.events;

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

    private static final String TOPIC = "receipt-events";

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
            case "ReceiptCreated" -> eventReceiver.onReceiptCreated(event);
            case "ReceiptUpdated" -> eventReceiver.onReceiptUpdated(event);
            case "ReceiptDeleted" -> eventReceiver.onReceiptDeleted(event);
            default -> log.warn(
                    "Unknown event type '{}' for event ID: {}",
                    event.getEventType(),
                    event.getEventId()
            );
        }
    }
}
