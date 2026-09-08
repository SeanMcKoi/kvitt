package com.backend.receiptservice.events;

import com.backend.receiptservice.receipt.Receipt;

public interface EventSender {

    void publishReceiptCreated(Receipt receipt);

    void publishReceiptUpdated(Receipt receipt);

    void publishReceiptDeleted(Long receiptId, Long userId);
}