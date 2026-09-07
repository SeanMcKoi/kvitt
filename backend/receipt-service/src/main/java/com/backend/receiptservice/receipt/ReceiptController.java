package com.backend.receiptservice.receipt;

import com.backend.receiptservice.ocr.OcrService;
import com.backend.receiptservice.ocr.OcrResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/receipts")
@RequiredArgsConstructor
public class ReceiptController {

    private final ReceiptService receiptService;
    private final OcrService ocrService; // Byttet ut ocrProcessor med din ekte OcrService!

    // POST /api/receipts/ocr
    @PostMapping(value = "/ocr", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Receipt> uploadReceiptOcr(
            @RequestParam("file") MultipartFile file,
            @RequestHeader(value = "X-User-Id", defaultValue = "42") Long userId) throws Exception {

        // 1. Kjør bildeanalysen gjennom din gjenbrukte Tesseract-tjeneste
        OcrResponse ocrData = ocrService.extractText(file);

        // 2. Map OcrResponse over til din ekte mikrotjeneste-entitet
        Receipt extractedReceipt = new Receipt();
        extractedReceipt.setStoreName(ocrData.merchant() != null ? ocrData.merchant() : "Ukjent Butikk");

        // Forenklet dato-fallback: bruker dagens dato hvis regexen feilet lokalt
        extractedReceipt.setReceiptDate(LocalDate.now());

        // Knytt de parsete varene direkte til kvitteringen
        if (ocrData.items() != null) {
            extractedReceipt.setItems(ocrData.items());
        }

        // 3. Lagre i databasen (Kalkulerer totalbeløp og trigger eventer automatisk)
        Receipt saved = receiptService.createReceipt(extractedReceipt, userId);

        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // POST /api/receipts (Manuell opprettelse)
    @PostMapping
    public ResponseEntity<Receipt> createReceipt(@RequestBody Receipt receipt, @RequestHeader(value = "X-User-Id", defaultValue = "42") Long userId) {
        Receipt created = receiptService.createReceipt(receipt, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // GET /api/receipts (Hent alle rader i databasen)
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
