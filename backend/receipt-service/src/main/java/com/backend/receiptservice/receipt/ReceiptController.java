package com.backend.receiptservice.receipt;

import com.backend.receiptservice.ocr.OcrService;
import com.backend.receiptservice.ocr.model.OcrResponse;
import com.backend.receiptservice.ocr.parser.Merchants;
import com.backend.receiptservice.receipt.dto.ReceiptCreateDto;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/receipts")
@RequiredArgsConstructor
public class ReceiptController {

    private final ReceiptService receiptService;
    private final OcrService ocrService;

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
                            schema = @Schema(
                                    type = "string",
                                    format = "binary"
                            )
                    )
            )
            @RequestParam("file") MultipartFile file,
            @RequestHeader("X-User-Id") Long userId
    ) {
        try {
            OcrResponse ocrData =
                    ocrService.extractText(file);

            Receipt receipt = new Receipt();

            receipt.setStoreName(
                    ocrData.merchant() != null
                            ? ocrData.merchant()
                            : "Ukjent Butikk"
            );

            receipt.setLocation(
                    ocrData.location()
            );

            receipt.setReceiptDate(
                    ocrData.receiptDate()
            );

            receipt.setTotalAmount(
                    ocrData.total()
            );

            if (ocrData.items() != null) {
                receipt.setItems(
                        ocrData.items()
                );
            }

            receipt.setUserId(userId);

            return ResponseEntity
                    .status(HttpStatus.OK)
                    .body(receipt);

        } catch (Exception e) {
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .build();
        }
    }

    @PostMapping
    public ResponseEntity<Receipt> createReceipt(
            @RequestBody ReceiptCreateDto dto,
            @RequestHeader("X-User-Id") Long userId
    ) {
        Receipt receipt =
                convertToEntity(dto);

        Receipt created =
                receiptService.createReceipt(
                        receipt,
                        userId
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(created);
    }

    @GetMapping
    public ResponseEntity<List<Receipt>> getReceipts(
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity.ok(
                receiptService.getReceiptsByUserId(userId)
        );
    }

    @GetMapping("/merchants")
    public ResponseEntity<List<String>> getMerchants() {
        List<String> merchants =
                Arrays.stream(Merchants.values())
                        .map(Merchants::getValue)
                        .collect(Collectors.toList());

        return ResponseEntity.ok(merchants);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Receipt> getReceiptById(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity.ok(
                receiptService.getReceiptById(
                        id,
                        userId
                )
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Receipt> updateReceipt(
            @PathVariable Long id,
            @RequestBody ReceiptCreateDto dto,
            @RequestHeader("X-User-Id") Long userId
    ) {
        Receipt updatedReceipt =
                convertToEntity(dto);

        Receipt updated =
                receiptService.updateReceipt(
                        id,
                        updatedReceipt,
                        userId
                );

        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReceipt(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId
    ) {
        receiptService.deleteReceipt(
                id,
                userId
        );

        return ResponseEntity
                .noContent()
                .build();
    }

    private Receipt convertToEntity(
            ReceiptCreateDto dto
    ) {
        Receipt receipt = new Receipt();

        receipt.setStoreName(
                dto.getStoreName()
        );

        receipt.setReceiptDate(
                dto.getReceiptDate()
        );

        receipt.setLocation(
                dto.getLocation()
        );

        List<ReceiptItem> items =
                dto.getItems() != null
                        ? dto.getItems()
                        .stream()
                        .map(itemDto -> {

                            ReceiptItem item =
                                    new ReceiptItem();

                            item.setName(
                                    itemDto.getName()
                            );

                            item.setQuantity(
                                    itemDto.getQuantity()
                            );

                            item.setPrice(
                                    itemDto.getPrice()
                            );

                            item.setCategory(
                                    itemDto.getCategory()
                            );

                            return item;
                        })
                        .collect(Collectors.toList())
                        : Collections.emptyList();

        receipt.setItems(items);

        BigDecimal total =
                items.stream()
                        .map(item -> {

                            BigDecimal quantity =
                                    item.getQuantity() != null
                                            ? item.getQuantity()
                                            : BigDecimal.ONE;

                            BigDecimal price =
                                    item.getPrice() != null
                                            ? item.getPrice()
                                            : BigDecimal.ZERO;

                            return price.multiply(quantity);
                        })
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add
                        );

        receipt.setTotalAmount(total);

        return receipt;
    }
}