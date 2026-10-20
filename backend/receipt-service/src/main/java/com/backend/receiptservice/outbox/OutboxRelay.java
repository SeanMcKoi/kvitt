package com.backend.receiptservice.outbox;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.errors.RetriableException;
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
import java.util.concurrent.TimeoutException;

/**
 * Publishes outbox events to Kafka, oldest first. An event is marked published only once
 * Kafka has acknowledged it, so every event is delivered at least once; consumers are
 * idempotent, so the occasional duplicate (a crash between the send and the mark) is harmless.
 *
 * - The relay stops at the first event it can't send and retries on the next run, so events
 * are never published out of order.
 * - Except for an event Kafka itself rejects (too large, invalid topic, ...): retrying won't
 * help, so after max-attempts it is set aside (failed_at) and the events behind it go out.
 * Kafka being unreachable is not counted, so an outage never sets events aside.
 */
@Slf4j
@Component
@Profile("kafka")
public class OutboxRelay {

    private static final int SEND_TIMEOUT_SECONDS = 10;
    private static final int MAX_ERROR_LENGTH = 1000;

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final TransactionTemplate transaction;
    private final Duration retention;
    private final int maxAttempts;

    public OutboxRelay(
            OutboxEventRepository outboxEventRepository,
            KafkaTemplate<String, String> kafkaTemplate,
            PlatformTransactionManager transactionManager,
            @Value("${kvitt.outbox.retention:7d}") Duration retention,
            @Value("${kvitt.outbox.max-attempts:5}") int maxAttempts
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.transaction = new TransactionTemplate(transactionManager);
        this.retention = retention;
        this.maxAttempts = maxAttempts;
    }

    @Scheduled(fixedDelayString = "${kvitt.outbox.poll-interval:500ms}")
    public void publishPending() {
        transaction.executeWithoutResult(status -> {

            if (!outboxEventRepository.tryAcquireRelayLock()) {
                return;
            }

            List<OutboxEvent> pending =
                    outboxEventRepository.findTop100ByPublishedAtIsNullAndFailedAtIsNullOrderByIdAsc();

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
                    if (isTransient(e)) {
                        log.warn(
                                "Could not publish outbox event #{} '{}'; will retry: {}",
                                event.getId(),
                                event.getEventType(),
                                e.getMessage()
                        );
                        return;
                    }

                    if (!recordRejection(event, e)) {
                        return;
                    }
                }
            }
        });
    }

    /**
     * Counts a send Kafka rejected. Returns true if the event was set aside, so the relay can go
     * on with the events behind it.
     */
    private boolean recordRejection(OutboxEvent event, Exception e) {
        String error = String.valueOf(rootCause(e));

        event.setAttempts(event.getAttempts() + 1);
        event.setLastError(error.length() > MAX_ERROR_LENGTH ? error.substring(0, MAX_ERROR_LENGTH) : error);

        if (event.getAttempts() < maxAttempts) {
            log.warn(
                    "Kafka rejected outbox event #{} '{}' (attempt {} of {}); will retry: {}",
                    event.getId(),
                    event.getEventType(),
                    event.getAttempts(),
                    maxAttempts,
                    error
            );
            return false;
        }

        event.setFailedAt(LocalDateTime.now());

        log.error(
                "Giving up on outbox event #{} '{}' for {} after {} attempts; it is kept with failed_at set: {}",
                event.getId(),
                event.getEventType(),
                event.getTopic(),
                event.getAttempts(),
                error
        );
        return true;
    }

    // Kafka unreachable or slow: worth retrying, and not the event's fault
    private static boolean isTransient(Throwable e) {
        for (Throwable cause = e; cause != null; cause = cause.getCause()) {
            if (cause instanceof RetriableException || cause instanceof TimeoutException) {
                return true;
            }
        }
        return false;
    }

    private static Throwable rootCause(Throwable e) {
        Throwable cause = e;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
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
