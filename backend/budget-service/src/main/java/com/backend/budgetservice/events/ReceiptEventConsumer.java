package com.backend.budgetservice.events;

import com.backend.budgetservice.receipt.Receipt;
import com.backend.budgetservice.receipt.ReceiptRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ReceiptEventConsumer {

    private final ReceiptRepository receiptRepository;

    public ReceiptEventConsumer(ReceiptRepository receiptRepository) {
        this.receiptRepository = receiptRepository;
    }

    @KafkaListener(
            topics = "receipt-events",
            groupId = "budget-service"
    )
    @Transactional
    public void consume(ReceiptEvent event) {

        if (event.getEventType() == null) {
            return;
        }

        switch (event.getEventType()) {

            case "ReceiptCreated":
            case "ReceiptUpdated":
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

            case "ReceiptDeleted":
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