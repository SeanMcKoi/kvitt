package com.backend.receiptservice.scan;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically picks up scans that would otherwise never finish: scans whose worker died
 * mid-OCR (e.g. a restart), and queued scans whose request was lost (dead-lettered, or
 * rejected by the local executor).
 */
@Component
public class ScanRecoveryScheduler {

    private final ReceiptScanService receiptScanService;

    public ScanRecoveryScheduler(ReceiptScanService receiptScanService) {
        this.receiptScanService = receiptScanService;
    }

    @Scheduled(
            initialDelayString = "${kvitt.scan.recovery-interval:30s}",
            fixedDelayString = "${kvitt.scan.recovery-interval:30s}"
    )
    public void recover() {
        receiptScanService.recoverStaleScans();
        receiptScanService.requestForgottenScans();
    }
}
