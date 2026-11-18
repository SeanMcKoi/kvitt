package com.backend.receiptservice.scan;

import com.backend.kvitt.events.ReceiptScanEventTypes;
import com.backend.receiptservice.events.EventSender;
import com.backend.receiptservice.ocr.ItemCategorizer;
import com.backend.receiptservice.ocr.OcrClient;
import com.backend.receiptservice.ocr.OcrResponse;
import com.backend.receiptservice.receipt.Receipt;
import com.backend.receiptservice.receipt.ReceiptService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ReceiptScanServiceTests {

    private final OcrClient ocrClient = mock(OcrClient.class);
    private final EventSender eventSender = mock(EventSender.class);
    private final ReceiptScanRepository scanRepository = mock(ReceiptScanRepository.class);
    private final ReceiptScanImageRepository imageRepository = mock(ReceiptScanImageRepository.class);
    private final ReceiptService receiptService = mock(ReceiptService.class);

    private final ReceiptScanService service = new ReceiptScanService(
            ocrClient,
            new ItemCategorizer(),
            eventSender,
            scanRepository,
            imageRepository,
            receiptService,
            mock(PlatformTransactionManager.class),
            Duration.ofMinutes(5),
            Duration.ofMinutes(5),
            3
    );

    private static ReceiptScan scan(ScanStatus status) {
        ReceiptScan scan = new ReceiptScan("scan-1", 1L, "receipt.jpg", "image/jpeg");
        scan.changeStatus(status);
        return scan;
    }

    @Test
    void uploadStoresScanAndImageAndRequestsScan() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "receipt.jpg", "image/jpeg", new byte[]{1, 2, 3});

        ReceiptScan scan = service.submitScan(file, 1L);

        assertEquals(ScanStatus.QUEUED, scan.getStatus());
        verify(scanRepository).save(scan);
        verify(imageRepository).save(any(ReceiptScanImage.class));
        verify(eventSender).requestReceiptScan(scan.getId(), 1L);
        // OCR runs later, in the worker, not in the upload request
        verifyNoInteractions(ocrClient);
    }

    @Test
    void processingStoresDraftAndPublishesCompleted() throws Exception {
        ReceiptScan scan = scan(ScanStatus.PROCESSING);

        when(scanRepository.claim(eq("scan-1"), eq(ScanStatus.QUEUED), eq(ScanStatus.PROCESSING), any()))
                .thenReturn(1);
        when(scanRepository.findById("scan-1")).thenReturn(Optional.of(scan));
        when(scanRepository.findByIdForUpdate("scan-1")).thenReturn(Optional.of(scan));
        when(imageRepository.findById("scan-1"))
                .thenReturn(Optional.of(new ReceiptScanImage("scan-1", new byte[]{1})));

        OcrResponse.Item item = new OcrResponse.Item("Melk", BigDecimal.ONE, new BigDecimal("24.90"));

        when(ocrClient.read(any(byte[].class), eq("image/jpeg")))
                .thenReturn(new OcrResponse("REMA 1000", null, null, new BigDecimal("24.90"),
                        List.of(item), "raw", List.of()));

        service.process("scan-1");

        assertEquals(ScanStatus.READY_FOR_REVIEW, scan.getStatus());
        assertEquals("REMA 1000", scan.getStoreName());
        assertEquals(1, scan.getDraftItems().size());
        assertEquals("DAIRY_AND_EGGS", scan.getDraftItems().get(0).getCategory());
        verify(eventSender).publishReceiptScanEvent(scan, ReceiptScanEventTypes.COMPLETED);
    }

    @Test
    void processingSkipsScanAnotherWorkerClaimed() throws Exception {
        when(scanRepository.claim(any(), any(), any(), any())).thenReturn(0);

        service.process("scan-1");

        verify(ocrClient, never()).read(any(byte[].class), any());
        verifyNoInteractions(eventSender);
    }

    @Test
    void resultOfDiscardedScanIsDropped() throws Exception {
        ReceiptScan scan = scan(ScanStatus.PROCESSING);

        when(scanRepository.claim(any(), any(), any(), any())).thenReturn(1);
        when(imageRepository.findById("scan-1"))
                .thenReturn(Optional.of(new ReceiptScanImage("scan-1", new byte[]{1})));
        when(ocrClient.read(any(byte[].class), any()))
                .thenReturn(new OcrResponse("KIWI", null, null, null, List.of(), "raw", List.of()));

        // The user discards the scan while OCR is running
        ReceiptScan discarded = scan(ScanStatus.DISCARDED);
        when(scanRepository.findById("scan-1")).thenReturn(Optional.of(scan));
        when(scanRepository.findByIdForUpdate("scan-1")).thenReturn(Optional.of(discarded));

        service.process("scan-1");

        assertEquals(ScanStatus.DISCARDED, discarded.getStatus());
        verifyNoInteractions(eventSender);
    }

    @Test
    void submitCreatesReceiptOnce() {
        ReceiptScan scan = scan(ScanStatus.READY_FOR_REVIEW);
        Receipt saved = new Receipt();
        saved.setId(42L);

        when(scanRepository.findByIdAndUserIdForUpdate("scan-1", 1L)).thenReturn(Optional.of(scan));
        when(receiptService.createReceipt(any(), eq(1L))).thenReturn(saved);
        when(receiptService.getReceiptById(42L, 1L)).thenReturn(saved);

        ReceiptScanService.SubmitResult first = service.submit("scan-1", 1L, new Receipt());
        ReceiptScanService.SubmitResult second = service.submit("scan-1", 1L, new Receipt());

        assertTrue(first.created());
        assertFalse(second.created());
        assertSame(saved, second.receipt());
        assertEquals(ScanStatus.SUBMITTED, scan.getStatus());
        assertEquals(42L, scan.getReceiptId());

        verify(receiptService, times(1)).createReceipt(any(), anyLong());
        verify(imageRepository).deleteById("scan-1");
        verify(eventSender, times(1)).publishReceiptScanEvent(scan, ReceiptScanEventTypes.SUBMITTED);
    }

    @Test
    void submitRejectsScanThatIsNotReady() {
        when(scanRepository.findByIdAndUserIdForUpdate("scan-1", 1L))
                .thenReturn(Optional.of(scan(ScanStatus.DISCARDED)));

        ResponseStatusException e = assertThrows(
                ResponseStatusException.class,
                () -> service.submit("scan-1", 1L, new Receipt())
        );

        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        verify(receiptService, never()).createReceipt(any(), anyLong());
    }

    @Test
    void otherUsersScanIsNotFound() {
        when(scanRepository.findByIdAndUserIdForUpdate("scan-1", 2L)).thenReturn(Optional.empty());

        ResponseStatusException e = assertThrows(
                ResponseStatusException.class,
                () -> service.discard("scan-1", 2L)
        );

        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void discardingTwiceOnlyPublishesOnce() {
        ReceiptScan scan = scan(ScanStatus.READY_FOR_REVIEW);
        when(scanRepository.findByIdAndUserIdForUpdate("scan-1", 1L)).thenReturn(Optional.of(scan));

        service.discard("scan-1", 1L);
        service.discard("scan-1", 1L);

        assertEquals(ScanStatus.DISCARDED, scan.getStatus());
        verify(eventSender, times(1)).publishReceiptScanEvent(scan, ReceiptScanEventTypes.DISCARDED);
    }

    @Test
    void retryRequeuesFailedScan() {
        ReceiptScan scan = scan(ScanStatus.FAILED);
        scan.setAttempts(1);
        scan.setErrorMessage("boom");

        when(scanRepository.findByIdAndUserIdForUpdate("scan-1", 1L)).thenReturn(Optional.of(scan));
        when(imageRepository.existsById("scan-1")).thenReturn(true);

        service.retry("scan-1", 1L);

        assertEquals(ScanStatus.QUEUED, scan.getStatus());
        assertEquals(0, scan.getAttempts());
        assertNull(scan.getErrorMessage());
        verify(eventSender).publishReceiptScanEvent(scan, ReceiptScanEventTypes.RETRIED);
        verify(eventSender).requestReceiptScan("scan-1", 1L);
    }

    @Test
    void interruptedScanIsRequeued() {
        ReceiptScan stale = scan(ScanStatus.PROCESSING);
        stale.setAttempts(1);
        stale.setProcessingStartedAt(LocalDateTime.now().minusMinutes(10));

        when(scanRepository.findByStatusAndProcessingStartedAtBefore(eq(ScanStatus.PROCESSING), any()))
                .thenReturn(List.of(stale));

        service.recoverStaleScans();

        verify(scanRepository).requeue(
                eq("scan-1"),
                eq(stale.getProcessingStartedAt()),
                eq(ScanStatus.PROCESSING),
                eq(ScanStatus.QUEUED),
                any()
        );
        // The requeue matched no row in this mock, so nothing is requested
        verify(eventSender, never()).requestReceiptScan(any(), any());
    }

    @Test
    void requeuedScanIsRequestedAgain() {
        ReceiptScan stale = scan(ScanStatus.PROCESSING);
        stale.setAttempts(1);
        stale.setProcessingStartedAt(LocalDateTime.now().minusMinutes(10));

        when(scanRepository.findByStatusAndProcessingStartedAtBefore(eq(ScanStatus.PROCESSING), any()))
                .thenReturn(List.of(stale));
        when(scanRepository.requeue(any(), any(), any(), any(), any())).thenReturn(1);

        service.recoverStaleScans();

        verify(eventSender).requestReceiptScan("scan-1", 1L);
    }

    @Test
    void forgottenQueuedScanIsRequestedAgain() {
        ReceiptScan queued = scan(ScanStatus.QUEUED);

        when(scanRepository.findIdsByStatusUpdatedBefore(eq(ScanStatus.QUEUED), any(), any()))
                .thenReturn(List.of("scan-1"));
        when(scanRepository.findByIdForUpdate("scan-1")).thenReturn(Optional.of(queued));

        service.requestForgottenScans();

        verify(eventSender).requestReceiptScan("scan-1", 1L);
    }

    @Test
    void scanInterruptedTooOftenFails() {
        ReceiptScan stale = scan(ScanStatus.PROCESSING);
        stale.setAttempts(3);
        stale.setProcessingStartedAt(LocalDateTime.now().minusMinutes(10));

        when(scanRepository.findByStatusAndProcessingStartedAtBefore(eq(ScanStatus.PROCESSING), any()))
                .thenReturn(List.of(stale));
        when(scanRepository.findByIdForUpdate("scan-1")).thenReturn(Optional.of(stale));

        service.recoverStaleScans();

        assertEquals(ScanStatus.FAILED, stale.getStatus());
        verify(scanRepository, never()).requeue(any(), any(), any(), any(), any());
        verify(eventSender).publishReceiptScanEvent(stale, ReceiptScanEventTypes.FAILED);
    }
}
