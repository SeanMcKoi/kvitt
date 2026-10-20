package com.backend.receiptservice.outbox;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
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
            Duration.ofDays(7)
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
        when(repository.findTop100ByPublishedAtIsNullOrderByIdAsc()).thenReturn(List.of(first, second));
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(sent());

        relay.publishPending();

        var order = inOrder(kafkaTemplate);
        order.verify(kafkaTemplate).send("topic", "key-1", "{\"id\":1}");
        order.verify(kafkaTemplate).send("topic", "key-2", "{\"id\":2}");
        assertNotNull(first.getPublishedAt());
        assertNotNull(second.getPublishedAt());
    }

    @Test
    void stopsAtFirstFailureSoLaterEventsAreNotPublishedOutOfOrder() {
        OutboxEvent first = event(1);
        OutboxEvent second = event(2);

        when(repository.tryAcquireRelayLock()).thenReturn(true);
        when(repository.findTop100ByPublishedAtIsNullOrderByIdAsc()).thenReturn(List.of(first, second));
        when(kafkaTemplate.send(any(), any(), any()))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Kafka is down")));

        relay.publishPending();

        verify(kafkaTemplate, times(1)).send(any(), any(), any());
        assertNull(first.getPublishedAt());
        assertNull(second.getPublishedAt());
    }

    @Test
    void doesNothingWhenAnotherInstanceHoldsTheRelayLock() {
        when(repository.tryAcquireRelayLock()).thenReturn(false);

        relay.publishPending();

        verify(repository, never()).findTop100ByPublishedAtIsNullOrderByIdAsc();
        verifyNoInteractions(kafkaTemplate);
    }
}
