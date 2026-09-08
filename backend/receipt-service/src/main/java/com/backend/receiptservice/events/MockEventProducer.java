package com.backend.receiptservice.events;

import com.backend.receiptservice.receipt.Receipt;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("!kafka")
public class MockEventProducer implements EventSender {

    @Override
    public void publishReceiptCreated(Receipt receipt) {
        log.info(
                "[LOCAL-MOCK] Event 'ReceiptCreated' triggered for receipt #{}",
                receipt.getId()
        );
    }

    @Override
    public void publishReceiptUpdated(Receipt receipt) {
        log.info(
                "[LOCAL-MOCK] Event 'ReceiptUpdated' triggered for receipt #{}",
                receipt.getId()
        );
    }

    @Override
    public void publishReceiptDeleted(Long receiptId, Long userId) {
        log.info(
                "[LOCAL-MOCK] Event 'ReceiptDeleted' triggered for receipt #{}",
                receiptId
        );
    }
}