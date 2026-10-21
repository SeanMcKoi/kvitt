package com.backend.receiptservice.scan;

import com.backend.kvitt.events.KvittTopics;
import com.backend.kvitt.events.ReceiptScanRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * The scan worker. Kafka spreads the receipt-scan-requests partitions over every
 * receipt-service instance in the receipt-scan-workers group, and a worker only fetches a new
 * request when it is free, so adding instances adds OCR capacity.
 *
 * <p>One record per poll: OCR takes seconds, and a large batch could exceed
 * max.poll.interval.ms, making Kafka think the worker died and hand its partitions to another.
 */
@Slf4j
@Component
@Profile("kafka")
public class ScanRequestListener {

    private final ReceiptScanService receiptScanService;

    public ScanRequestListener(ReceiptScanService receiptScanService) {
        this.receiptScanService = receiptScanService;
    }

    @KafkaListener(
            topics = KvittTopics.RECEIPT_SCAN_REQUESTS,
            groupId = "receipt-scan-workers",
            concurrency = "${kvitt.scan.threads:2}",
            properties = "max.poll.records=1"
    )
    public void onScanRequested(ReceiptScanRequest request) {
        if (request.getScanId() == null) {
            log.warn("Skipping scan request without a scan id: {}", request);
            return;
        }

        receiptScanService.process(request.getScanId());
    }
}
