package com.backend.budgetservice.events;

import com.backend.budgetservice.receipt.Receipt;
import com.backend.budgetservice.receipt.ReceiptRepository;
import com.backend.kvitt.events.KvittTopics;
import com.backend.kvitt.events.ReceiptEvent;
import com.backend.kvitt.events.ReceiptEventTypes;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("kafka")
public class ReceiptEventConsumer {

    private final ReceiptRepository receiptRepository;

    public ReceiptEventConsumer(ReceiptRepository receiptRepository) {
        this.receiptRepository = receiptRepository;
    }

    @KafkaListener(
            topics = KvittTopics.RECEIPT_EVENTS,
            groupId = "budget-service"
    )
    @Transactional
    public void consume(ReceiptEvent event) {

        if (event.getEventType() == null) {
            return;
        }

        switch (event.getEventType()) {

            case ReceiptEventTypes.CREATED:
            case ReceiptEventTypes.UPDATED:
                if (event.getReceiptId() == null || event.getUserId() == null) {
                    return;
                }

                Receipt receipt = new Receipt(
                        event.getReceiptId(),
                        event.getUserId(),
                        event.getReceiptDate(),
                        event.getTotalAmount()
                );

                receiptRepository.save(receipt);
                break;

            case ReceiptEventTypes.DELETED:
                if (event.getReceiptId() == null) {
                    return;
                }

                receiptRepository.findById(event.getReceiptId())
                        .ifPresent(receiptRepository::delete);
                break;

            default:
                break;
        }
    }
}