package com.backend.notificationservice.events;

import com.backend.notificationservice.notification.NotificationChangeTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@Profile("kafka")
public class NotificationKafkaTopicConfig {

    // One partition: every instance reads all of it anyway, and it carries tiny messages.
    @Bean
    public NewTopic notificationChangesTopic() {
        return TopicBuilder.name(NotificationChangeTopics.NOTIFICATION_CHANGES)
                .partitions(1)
                .replicas(1)
                .build();
    }
}
