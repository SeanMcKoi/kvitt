package com.backend.receiptservice.events;

import com.backend.receiptservice.receipt.Receipt;
import com.backend.receiptservice.scan.ReceiptScan;

 // Sends the events receipt-service produces. Call these inside the transaction that makes the
 // Change: with the kafka profile they are written to the outbox and published after commit.
public interface EventSender {

    void publishReceiptCreated(Receipt receipt);

    void publishReceiptUpdated(Receipt receipt);

    void publishReceiptDeleted(Long receiptId, Long userId);

    // Publishes a change in a scan's lifecycle; eventType is one of ReceiptScanEventTypes.
    void publishReceiptScanEvent(ReceiptScan scan, String eventType);

    // Asks a scan worker to run OCR on the scan.
    void requestReceiptScan(String scanId, Long userId);
}