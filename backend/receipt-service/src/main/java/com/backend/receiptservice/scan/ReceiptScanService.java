package com.backend.receiptservice.scan;

import com.backend.kvitt.events.ReceiptScanEventTypes;
import com.backend.receiptservice.events.EventSender;
import com.backend.receiptservice.ocr.ItemCategorizer;
import com.backend.receiptservice.ocr.OcrClient;
import com.backend.receiptservice.ocr.OcrResponse;
import com.backend.receiptservice.ocr.ReceiptParsingException;
import com.backend.receiptservice.receipt.Receipt;
import com.backend.receiptservice.receipt.ReceiptService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

/**
 * Scans receipt images in the background and manages the resulting drafts.
 *
 * <p>Every upload is stored as a {@link ReceiptScan} (with its image), and a scan request is
 * written to the outbox in the same transaction. OutboxRelay publishes it to
 * receipt-scan-requests, and ScanRequestListener (on any instance) runs {@link #process}.
 * A scan is moved from QUEUED to PROCESSING by an atomic update, so a duplicate request is a
 * no-op.
 *
 * <p>Each state change writes a ReceiptScanEvent to the outbox in the same transaction;
 * notification-service turns those into notifications.
 */
@Slf4j
@Service
public class ReceiptScanService {

    private static final String UNKNOWN_STORE = "Ukjent Butikk";

    private final OcrClient ocrClient;
    private final ItemCategorizer categorizer;
    private final EventSender eventSender;
    private final ReceiptScanRepository scanRepository;
    private final ReceiptScanImageRepository imageRepository;
    private final ReceiptService receiptService;
    private final TransactionTemplate transaction;
    private final Duration processingTimeout;
    private final Duration requestTimeout;
    private final int maxAttempts;

    public ReceiptScanService(
            OcrClient ocrClient,
            ItemCategorizer categorizer,
            EventSender eventSender,
            ReceiptScanRepository scanRepository,
            ReceiptScanImageRepository imageRepository,
            ReceiptService receiptService,
            PlatformTransactionManager transactionManager,
            @Value("${kvitt.scan.processing-timeout:5m}") Duration processingTimeout,
            @Value("${kvitt.scan.request-timeout:5m}") Duration requestTimeout,
            @Value("${kvitt.scan.max-attempts:3}") int maxAttempts
    ) {
        this.ocrClient = ocrClient;
        this.categorizer = categorizer;
        this.eventSender = eventSender;
        this.scanRepository = scanRepository;
        this.imageRepository = imageRepository;
        this.receiptService = receiptService;
        this.transaction = new TransactionTemplate(transactionManager);
        this.processingTimeout = processingTimeout;
        this.requestTimeout = requestTimeout;
        this.maxAttempts = maxAttempts;
    }

    // --- Upload and processing ---

    /**
     * Stores the image and requests a scan, in one transaction: the upload is never lost, and
     * the request is only sent if the scan was saved.
     */
    public ReceiptScan submitScan(MultipartFile file, Long userId) throws IOException {
        ReceiptScan scan = new ReceiptScan(
                UUID.randomUUID().toString(),
                userId,
                file.getOriginalFilename(),
                file.getContentType()
        );

        byte[] imageBytes = file.getBytes();

        transaction.executeWithoutResult(status -> {
            scanRepository.save(scan);
            imageRepository.save(new ReceiptScanImage(scan.getId(), imageBytes));
            eventSender.requestReceiptScan(scan.getId(), userId);
        });

        log.info("Queued receipt scan {} for user #{}", scan.getId(), userId);

        return scan;
    }

    /** Runs OCR on a queued scan. Called by the scan worker for each scan request. */
    public void process(String scanId) {
        Integer claimed = transaction.execute(status ->
                scanRepository.claim(
                        scanId,
                        ScanStatus.QUEUED,
                        ScanStatus.PROCESSING,
                        LocalDateTime.now()
                )
        );

        if (claimed == null || claimed == 0) {
            log.info("Scan {} is not queued (already processed or discarded); skipping", scanId);
            return;
        }

        try {
            ReceiptScan scan = scanRepository.findById(scanId)
                    .orElseThrow(() -> new IllegalStateException("Scan disappeared"));

            ReceiptScanImage image = imageRepository.findById(scanId)
                    .orElseThrow(() -> new IllegalStateException("Image is missing"));

            OcrResponse result = ocrClient.read(image.getData(), scan.getContentType());

            finishProcessing(scanId, ReceiptScanEventTypes.COMPLETED, s -> applyDraft(s, result));

        } catch (ReceiptParsingException e) {
            log.warn("Receipt scan {} could not be parsed: {}", scanId, e.getMessage());

            failProcessing(
                    scanId,
                    "We couldn't read any text on the receipt. Try a sharper photo or add it manually."
            );

        } catch (Exception e) {
            log.error("Receipt scan {} failed", scanId, e);

            failProcessing(
                    scanId,
                    "We couldn't process the receipt image. Try again or add it manually."
            );
        }
    }

    private void applyDraft(ReceiptScan scan, OcrResponse result) {
        scan.setStoreName(result.merchant() != null ? result.merchant() : UNKNOWN_STORE);
        scan.setLocation(result.location());
        scan.setReceiptDate(result.receiptDate());
        scan.setTotalAmount(result.total());
        scan.setErrorMessage(null);

        List<ScanDraftItem> items = new ArrayList<>();

        if (result.items() != null) {
            result.items().forEach(item -> items.add(new ScanDraftItem(
                    item.name(),
                    item.quantity(),
                    item.price(),
                    categorizer.categorize(item.name())
            )));
        }

        scan.setDraftItems(items);
        scan.changeStatus(ScanStatus.READY_FOR_REVIEW);
    }

    private void failProcessing(String scanId, String message) {
        finishProcessing(scanId, ReceiptScanEventTypes.FAILED, scan -> {
            scan.setErrorMessage(message);
            scan.changeStatus(ScanStatus.FAILED);
        });
    }

    /**
     * Records the outcome of a scan and its event, unless the scan is no longer PROCESSING
     * (the user discarded it while OCR was running).
     */
    private void finishProcessing(String scanId, String eventType, Consumer<ReceiptScan> outcome) {
        transaction.executeWithoutResult(status -> {
            // Locked, so a discard running at the same time can't be overwritten
            ReceiptScan scan = scanRepository.findByIdForUpdate(scanId).orElse(null);

            if (scan == null || scan.getStatus() != ScanStatus.PROCESSING) {
                log.info("Dropping result of scan {}; it is no longer being processed", scanId);
                return;
            }

            outcome.accept(scan);
            eventSender.publishReceiptScanEvent(scan, eventType);
        });
    }

    // --- Recovery ---

    /**
     * Finds scans whose worker died (for example because the service restarted mid-scan) and
     * requests them again, or fails them after too many attempts.
     */
    public void recoverStaleScans() {
        LocalDateTime cutoff = LocalDateTime.now().minus(processingTimeout);

        for (ReceiptScan stale : scanRepository.findByStatusAndProcessingStartedAtBefore(
                ScanStatus.PROCESSING, cutoff)) {

            if (stale.getAttempts() >= maxAttempts) {
                log.warn("Scan {} was interrupted {} times; giving up", stale.getId(), stale.getAttempts());

                failProcessing(
                        stale.getId(),
                        "Scanning the receipt kept getting interrupted. Try again or add it manually."
                );
                continue;
            }

            transaction.executeWithoutResult(status -> {
                int requeued = scanRepository.requeue(
                        stale.getId(),
                        stale.getProcessingStartedAt(),
                        ScanStatus.PROCESSING,
                        ScanStatus.QUEUED,
                        LocalDateTime.now()
                );

                if (requeued > 0) {
                    eventSender.requestReceiptScan(stale.getId(), stale.getUserId());
                    log.info("Re-queued interrupted scan {}", stale.getId());
                }
            });
        }
    }

    /**
     * Requests scans again that have been QUEUED for too long. With the outbox, a request can't
     * get lost on the way to Kafka, but it can end up in the dead-letter topic, and without
     * Kafka the local executor may have rejected it.
     */
    public void requestForgottenScans() {
        List<String> forgotten = scanRepository.findIdsByStatusUpdatedBefore(
                ScanStatus.QUEUED,
                LocalDateTime.now().minus(requestTimeout),
                PageRequest.of(0, 20)
        );

        for (String scanId : forgotten) {
            transaction.executeWithoutResult(status ->
                    scanRepository.findByIdForUpdate(scanId)
                            .filter(scan -> scan.getStatus() == ScanStatus.QUEUED)
                            .ifPresent(scan -> {
                                // Restarts the clock, so it isn't requested again on the next sweep
                                scan.changeStatus(ScanStatus.QUEUED);
                                eventSender.requestReceiptScan(scan.getId(), scan.getUserId());
                                log.info("Requested forgotten scan {} again", scanId);
                            })
            );
        }
    }

    // --- Review ---

    public ReceiptScan getScan(String scanId, Long userId) {
        return scanRepository.findByIdAndUserId(scanId, userId)
                .orElseThrow(ReceiptScanService::scanNotFound);
    }

    public List<ReceiptScan> getScans(Long userId, Collection<ScanStatus> statuses) {
        return scanRepository.findByUserIdAndStatusInOrderByCreatedAtDesc(userId, statuses);
    }

    public record SubmitResult(Receipt receipt, boolean created) {
    }

    /**
     * Saves the verified draft as a receipt. Idempotent: the scan row is locked, so a second
     * submit (double click, second tab, retried request) gets the receipt the first one created
     * instead of a duplicate.
     */
    public SubmitResult submit(String scanId, Long userId, Receipt receipt) {
        return transaction.execute(status -> {
            ReceiptScan scan = lockScan(scanId, userId);

            if (scan.getStatus() == ScanStatus.SUBMITTED) {
                return new SubmitResult(
                        receiptService.getReceiptById(scan.getReceiptId(), userId),
                        false
                );
            }

            if (scan.getStatus() != ScanStatus.READY_FOR_REVIEW) {
                throw new ResponseStatusException(
                        CONFLICT,
                        "This scan can't be submitted; it is " + scan.getStatus()
                );
            }

            Receipt saved = receiptService.createReceipt(receipt, userId);

            scan.setReceiptId(saved.getId());
            scan.changeStatus(ScanStatus.SUBMITTED);
            imageRepository.deleteById(scanId);

            eventSender.publishReceiptScanEvent(scan, ReceiptScanEventTypes.SUBMITTED);

            return new SubmitResult(saved, true);
        });
    }

    /** Throws the scan away. Discarding twice is a no-op; a submitted scan can't be discarded. */
    public void discard(String scanId, Long userId) {
        transaction.executeWithoutResult(status -> {
            ReceiptScan scan = lockScan(scanId, userId);

            if (scan.getStatus() == ScanStatus.DISCARDED) {
                return;
            }

            if (scan.getStatus() == ScanStatus.SUBMITTED) {
                throw new ResponseStatusException(
                        CONFLICT,
                        "This scan has already been saved as a receipt"
                );
            }

            scan.changeStatus(ScanStatus.DISCARDED);
            imageRepository.deleteById(scanId);

            eventSender.publishReceiptScanEvent(scan, ReceiptScanEventTypes.DISCARDED);
        });
    }

    /** Queues a failed scan again, using the stored image. */
    public ReceiptScan retry(String scanId, Long userId) {
        return transaction.execute(status -> {
            ReceiptScan scan = lockScan(scanId, userId);

            if (scan.getStatus() != ScanStatus.FAILED) {
                throw new ResponseStatusException(
                        CONFLICT,
                        "Only failed scans can be retried; this one is " + scan.getStatus()
                );
            }

            if (!imageRepository.existsById(scanId)) {
                throw new ResponseStatusException(
                        CONFLICT,
                        "The image for this scan is no longer available"
                );
            }

            scan.setAttempts(0);
            scan.setErrorMessage(null);
            scan.changeStatus(ScanStatus.QUEUED);

            eventSender.publishReceiptScanEvent(scan, ReceiptScanEventTypes.RETRIED);
            eventSender.requestReceiptScan(scanId, userId);

            return scan;
        });
    }

    private ReceiptScan lockScan(String scanId, Long userId) {
        return scanRepository.findByIdAndUserIdForUpdate(scanId, userId)
                .orElseThrow(ReceiptScanService::scanNotFound);
    }

    private static ResponseStatusException scanNotFound() {
        return new ResponseStatusException(NOT_FOUND, "Scan not found");
    }
}
