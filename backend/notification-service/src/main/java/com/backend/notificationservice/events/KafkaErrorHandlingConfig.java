package com.backend.notificationservice.events;

import com.backend.kvitt.events.KvittTopics;
import com.backend.kvitt.events.ReceiptScanEvent;
import com.backend.notificationservice.notification.NotificationChangeTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.util.backoff.ExponentialBackOff;

import java.util.HashMap;
import java.util.Map;

/**
 * What happens when a Kafka listener can't handle a message.
 *     - A listener that throws is retried with exponential backoff (1s, 2s, 4s, ... up to 10s
 *     apart, for about a minute), so a short outage such as a database restart heals itself.
 *     - After that, or straight away for a message that can't be deserialized, the message is
 *     moved to the topic's dead-letter topic (topic + ".DLT") with the exception in its headers,
 *     and the partition moves on. Nothing is dropped silently: dead letters can be inspected and
 *     replayed (see the README).
 */
@Configuration
@Profile("kafka")
public class KafkaErrorHandlingConfig {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaProperties kafkaProperties) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                deadLetterTemplate(kafkaProperties),
                // Partition -1 lets Kafka choose, so the dead-letter topic needs only one partition
                (record, exception) -> new TopicPartition(
                        record.topic() + KvittTopics.DEAD_LETTER_SUFFIX,
                        -1
                )
        );

        ExponentialBackOff backOff = new ExponentialBackOff(1_000, 2.0);
        backOff.setMaxInterval(10_000);
        backOff.setMaxElapsedTime(60_000);

        return new DefaultErrorHandler(recoverer, backOff);
    }

    @Bean
    public KafkaAdmin.NewTopics deadLetterTopics() {
        return new KafkaAdmin.NewTopics(
                deadLetterTopic(KvittTopics.RECEIPT_SCAN_EVENTS),
                deadLetterTopic(NotificationChangeTopics.NOTIFICATION_CHANGES)
        );
    }

    /**
     * A failed message is re-sent as it was received: the raw bytes if it couldn't be
     * deserialized, otherwise the deserialized object, written back as plain JSON. Not a bean,
     * so Spring Boot still creates its own default KafkaTemplate.
     */
    private static KafkaTemplate<String, Object> deadLetterTemplate(KafkaProperties kafkaProperties) {
        JacksonJsonSerializer<Object> json = new JacksonJsonSerializer<>();
        json.setAddTypeInfo(false);

        Map<Class<?>, Serializer<?>> serializers = new HashMap<>();
        serializers.put(byte[].class, new ByteArraySerializer());
        serializers.put(String.class, new StringSerializer());
        serializers.put(ReceiptScanEvent.class, json);

        DefaultKafkaProducerFactory<String, Object> producerFactory = new DefaultKafkaProducerFactory<>(
                kafkaProperties.buildProducerProperties(),
                new StringSerializer(),
                new DelegatingByTypeSerializer(serializers)
        );

        return new KafkaTemplate<>(producerFactory);
    }

    private static NewTopic deadLetterTopic(String topic) {
        return TopicBuilder.name(topic + KvittTopics.DEAD_LETTER_SUFFIX)
                .partitions(1)
                .replicas(1)
                .build();
    }
}
