package com.backend.receiptservice.events;

import com.backend.kvitt.events.KvittTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Creates the topics receipt-service produces at startup via KafkaAdmin rather than leaning on
 * broker-side auto-creation, which would give a single partition with no way to scale
 * consumers later.
 *
 * Three partitions is safe because every record is keyed (receipt id or scan id), so all events
 * for one receipt or scan land on the same partition and stay ordered relative to each other.
 */
@Configuration
@Profile("kafka")
public class KafkaTopicConfig {

    @Bean
    public NewTopic receiptEventsTopic() {
        return TopicBuilder.name(KvittTopics.RECEIPT_EVENTS)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic receiptScanEventsTopic() {
        return TopicBuilder.name(KvittTopics.RECEIPT_SCAN_EVENTS)
                .partitions(3)
                .replicas(1)
                .build();
    }

    // Partitions cap how many scan workers can run in parallel across all instances.
    @Bean
    public NewTopic receiptScanRequestsTopic() {
        return TopicBuilder.name(KvittTopics.RECEIPT_SCAN_REQUESTS)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
