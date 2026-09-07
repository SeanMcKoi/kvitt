package com.backend.receiptservice.receipt;

import com.backend.receiptservice.ocr.OcrService;
import com.backend.receiptservice.ocr.OcrResponse;
import com.backend.receiptservice.receipt.dto.ReceiptCreateDto;
import com.backend.receiptservice.receipt.dto.ReceiptItemDto;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/receipts")
@RequiredArgsConstructor
public class ReceiptController {

    private final ReceiptService receiptService;
    private final OcrService ocrService;

    // POST /api/receipts/ocr
    @PostMapping(
            value = "/ocr",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Receipt> uploadReceiptOcr(
            @Parameter(
                    description = "Last opp kvitteringsbilde som skal skannes via Tesseract OCR",
                    required = true,
                    content = @Content(
                            mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                            schema = @Schema(type = "string", format = "binary") // Tvinger frem filvelger i Swagger!
                    )
            )
            @RequestParam("file") MultipartFile file,
            @RequestHeader(value = "X-User-Id", defaultValue = "42") Long userId) {
        try {
            OcrResponse ocrData = ocrService.extractText(file);

            Receipt extractedReceipt = new Receipt();
            extractedReceipt.setStoreName(ocrData.merchant() != null ? ocrData.merchant() : "Ukjent Butikk");
            extractedReceipt.setLocation(ocrData.location());
            extractedReceipt.setReceiptDate(LocalDate.now());

            if (ocrData.items() != null) {
                extractedReceipt.setItems(ocrData.items());
            }

            Receipt saved = receiptService.createReceipt(extractedReceipt, userId);
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // POST /api/receipts (Manuell opprettelse)
    @PostMapping
    public ResponseEntity<Receipt> createReceipt(
            @RequestBody ReceiptCreateDto dto,
            @RequestHeader(value = "X-User-Id", defaultValue = "42") Long userId) {

        Receipt receiptEntity = convertToEntity(dto);
        Receipt created = receiptService.createReceipt(receiptEntity, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // GET /api/receipts (Hent alle)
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

    private Receipt convertToEntity(ReceiptCreateDto dto) {
        Receipt receipt = new Receipt();
        receipt.setStoreName(dto.getStoreName());
        receipt.setReceiptDate(dto.getReceiptDate());
        receipt.setLocation(dto.getLocation());

        if (dto.getItems() != null) {
            List<ReceiptItem> entityItems = dto.getItems().stream().map(itemDto -> {
                ReceiptItem item = new ReceiptItem();
                item.setName(itemDto.getName());
                item.setQuantity(itemDto.getQuantity());
                item.setPrice(itemDto.getPrice());
                item.setCategory(itemDto.getCategory());
                return item;
            }).collect(Collectors.toList());

            receipt.setItems(entityItems);
        }
        return receipt;
    }
}
