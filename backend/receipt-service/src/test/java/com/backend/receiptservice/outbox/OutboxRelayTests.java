package com.backend.receiptservice.outbox;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.RecordTooLargeException;
import org.apache.kafka.common.errors.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OutboxRelayTests {

    private final OutboxEventRepository repository = mock(OutboxEventRepository.class);

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);

    private final OutboxRelay relay = new OutboxRelay(
            repository,
            kafkaTemplate,
            mock(PlatformTransactionManager.class),
            Duration.ofDays(7),
            3
    );

    private static OutboxEvent event(long id) {
        OutboxEvent event = new OutboxEvent("topic", "key-" + id, "Type", "{\"id\":" + id + "}");
        event.setId(id);
        return event;
    }

    private static CompletableFuture<SendResult<String, String>> sent() {
        return CompletableFuture.completedFuture(new SendResult<>(
                new ProducerRecord<>("topic", "key", "value"),
                new RecordMetadata(new TopicPartition("topic", 0), 0, 0, 0, 0, 0)
        ));
    }

    @Test
    void publishesPendingEventsInOrderAndMarksThem() {
        OutboxEvent first = event(1);
        OutboxEvent second = event(2);

        when(repository.tryAcquireRelayLock()).thenReturn(true);
        when(repository.findTop100ByPublishedAtIsNullAndFailedAtIsNullOrderByIdAsc()).thenReturn(List.of(first, second));
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(sent());

        relay.publishPending();

        var order = inOrder(kafkaTemplate);
        order.verify(kafkaTemplate).send("topic", "key-1", "{\"id\":1}");
        order.verify(kafkaTemplate).send("topic", "key-2", "{\"id\":2}");
        assertNotNull(first.getPublishedAt());
        assertNotNull(second.getPublishedAt());
    }

    @Test
    void stopsWhileKafkaIsDownWithoutCountingAttempts() {
        OutboxEvent first = event(1);
        OutboxEvent second = event(2);

        when(repository.tryAcquireRelayLock()).thenReturn(true);
        when(repository.findTop100ByPublishedAtIsNullAndFailedAtIsNullOrderByIdAsc()).thenReturn(List.of(first, second));
        when(kafkaTemplate.send(any(), any(), any()))
                .thenReturn(CompletableFuture.failedFuture(new TimeoutException("Kafka is down")));

        for (int run = 0; run < 5; run++) {
            relay.publishPending();
        }

        // Only the first event is tried, so later events are never published out of order
        verify(kafkaTemplate, times(5)).send(eq("topic"), eq("key-1"), any());
        verify(kafkaTemplate, never()).send(eq("topic"), eq("key-2"), any());
        assertNull(first.getPublishedAt());
        assertEquals(0, first.getAttempts());
        assertNull(first.getFailedAt());
    }

    @Test
    void rejectedEventIsRetriedThenSetAsideSoTheRestGoOut() {
        OutboxEvent poison = event(1);
        OutboxEvent next = event(2);

        when(repository.tryAcquireRelayLock()).thenReturn(true);
        when(repository.findTop100ByPublishedAtIsNullAndFailedAtIsNullOrderByIdAsc())
                .thenReturn(List.of(poison, next));
        when(kafkaTemplate.send(eq("topic"), eq("key-1"), any()))
                .thenReturn(CompletableFuture.failedFuture(new RecordTooLargeException("too large")));
        when(kafkaTemplate.send(eq("topic"), eq("key-2"), any())).thenReturn(sent());

        relay.publishPending();
        relay.publishPending();

        // Held back while the poison event still has attempts left
        assertEquals(2, poison.getAttempts());
        assertNull(poison.getFailedAt());
        verify(kafkaTemplate, never()).send(eq("topic"), eq("key-2"), any());

        relay.publishPending();

        assertEquals(3, poison.getAttempts());
        assertNotNull(poison.getFailedAt());
        assertTrue(poison.getLastError().contains("too large"));
        assertNull(poison.getPublishedAt());
        assertNotNull(next.getPublishedAt());
    }

    @Test
    void doesNothingWhenAnotherInstanceHoldsTheRelayLock() {
        when(repository.tryAcquireRelayLock()).thenReturn(false);

        relay.publishPending();

        verify(repository, never()).findTop100ByPublishedAtIsNullAndFailedAtIsNullOrderByIdAsc();
        verifyNoInteractions(kafkaTemplate);
    }
}
