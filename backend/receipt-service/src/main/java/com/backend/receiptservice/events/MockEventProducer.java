package com.backend.receiptservice.events;

import com.backend.receiptservice.receipt.Receipt;
import com.backend.receiptservice.scan.ReceiptScan;
import com.backend.receiptservice.scan.ReceiptScanService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Used without the kafka profile: events are only logged, and scan requests run on a local
 * thread pool instead of going through Kafka, so scanning still works when running locally.
 */
@Slf4j
@Component
@Profile("!kafka")
public class MockEventProducer implements EventSender {

    private final TaskExecutor scanExecutor;

    // Provider, because ReceiptScanService itself depends on EventSender
    private final ObjectProvider<ReceiptScanService> receiptScanService;

    public MockEventProducer(
            @Qualifier("scanExecutor") TaskExecutor scanExecutor,
            ObjectProvider<ReceiptScanService> receiptScanService
    ) {
        this.scanExecutor = scanExecutor;
        this.receiptScanService = receiptScanService;
    }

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

    @Override
    public void publishReceiptScanEvent(ReceiptScan scan, String eventType) {
        log.info(
                "[LOCAL-MOCK] Event '{}' triggered for scan {}",
                eventType,
                scan.getId()
        );
    }

    @Override
    public void requestReceiptScan(String scanId, Long userId) {
        Runnable runScan = () -> scanExecutor.execute(() ->
                receiptScanService.getObject().process(scanId)
        );

        // Start only once the scan is committed, or the worker might not see it yet
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    runScan.run();
                }
            });
        } else {
            runScan.run();
        }
    }
}
