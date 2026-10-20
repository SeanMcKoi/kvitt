package com.backend.receiptservice.outbox;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Publishes outbox events to Kafka, oldest first. An event is marked published only once
 * Kafka has acknowledged it, so every event is delivered at least once; consumers are
 * idempotent, so the occasional duplicate (a crash between the send and the mark) is harmless.
 *
 * - The relay stops at the first event it can't send and retries on the next run, so events
 * are never published out of order.
 */
@Slf4j
@Component
@Profile("kafka")
public class OutboxRelay {

    private static final int SEND_TIMEOUT_SECONDS = 10;

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final TransactionTemplate transaction;
    private final Duration retention;

    public OutboxRelay(
            OutboxEventRepository outboxEventRepository,
            KafkaTemplate<String, String> kafkaTemplate,
            PlatformTransactionManager transactionManager,
            @Value("${kvitt.outbox.retention:7d}") Duration retention
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.transaction = new TransactionTemplate(transactionManager);
        this.retention = retention;
    }

    @Scheduled(fixedDelayString = "${kvitt.outbox.poll-interval:500ms}")
    public void publishPending() {
        transaction.executeWithoutResult(status -> {

            if (!outboxEventRepository.tryAcquireRelayLock()) {
                return;
            }

            List<OutboxEvent> pending =
                    outboxEventRepository.findTop100ByPublishedAtIsNullOrderByIdAsc();

            for (OutboxEvent event : pending) {
                try {
                    var result = kafkaTemplate
                            .send(event.getTopic(), event.getMessageKey(), event.getPayload())
                            .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);

                    event.setPublishedAt(LocalDateTime.now());

                    log.info(
                            "Published outbox event #{} '{}' to {} partition {} offset {}",
                            event.getId(),
                            event.getEventType(),
                            event.getTopic(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset()
                    );

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;

                } catch (Exception e) {
                    log.warn(
                            "Could not publish outbox event #{} '{}'; will retry: {}",
                            event.getId(),
                            event.getEventType(),
                            e.getMessage()
                    );
                    return;
                }
            }
        });
    }

    @Scheduled(cron = "${kvitt.outbox.cleanup-cron:0 0 * * * *}")
    public void deleteOldPublishedEvents() {
        Integer deleted = transaction.execute(status ->
                outboxEventRepository.deletePublishedBefore(LocalDateTime.now().minus(retention))
        );

        if (deleted != null && deleted > 0) {
            log.info("Deleted {} published outbox events", deleted);
        }
    }
}
