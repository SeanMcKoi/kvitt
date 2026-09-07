package com.backend.receiptservice.receipt;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/receipts")
@RequiredArgsConstructor
public class ReceiptController {

    private final ReceiptService receiptService;
    private final com.backend.receiptservice.ocr.OcrProcessor ocrProcessor;

    // POST /api/receipts/ocr
    @PostMapping(value = "/ocr", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Receipt> uploadReceiptOcr(
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file,
            @RequestHeader(value = "X-User-Id", defaultValue = "42") Long userId) {

        // 1. Send file to your OCR parser layer
        Receipt extractedReceipt = ocrProcessor.extractReceiptData(file);

        // 2. Save it using your existing logic (which automatically calculates total and sends Kafka events!)
        Receipt saved = receiptService.createReceipt(extractedReceipt, userId);

        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }


    // POST /api/receipts
    @PostMapping
    public ResponseEntity<Receipt> createReceipt(@RequestBody Receipt receipt, @RequestHeader(value = "X-User-Id", defaultValue = "42") Long userId) {
        // X-User-Id simulates passing authentication context from your API Gateway
        Receipt created = receiptService.createReceipt(receipt, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created); // Returns HTTP 201
    }

    @GetMapping
    public ResponseEntity<List<Receipt>> getAllReceipts() {
        return ResponseEntity.ok(receiptService.getAllReceipts());
    }

    // GET /api/receipts/{id}
    @GetMapping("/{id}")
    public ResponseEntity<Receipt> getReceiptById(@PathVariable Long id) {
        return ResponseEntity.ok(receiptService.getReceiptById(id));
    }

    // GET /api/receipts/user/{userId}
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Receipt>> getReceiptsByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(receiptService.getReceiptsByUserId(userId));
    }

    // DELETE /api/receipts/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReceipt(@PathVariable Long id) {
        receiptService.deleteReceipt(id);
        return ResponseEntity.noContent().build();
    }
}
