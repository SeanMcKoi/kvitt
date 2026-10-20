package com.backend.receiptservice.receipt;

import com.backend.receiptservice.ocr.parser.Merchants;
import com.backend.receiptservice.receipt.dto.ReceiptCreateDto;
import com.backend.receiptservice.scan.ReceiptScan;
import com.backend.receiptservice.scan.ReceiptScanService;
import com.backend.receiptservice.scan.ScanResponse;
import com.backend.receiptservice.scan.ScanStatus;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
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
    private final ReceiptScanService receiptScanService;

    /**
     * Stores a receipt image and scans it in the background. Returns at once; when the scan
     * finishes, notification-service tells the user the receipt is ready to verify.
     */
    @PostMapping(
            value = "/scan",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ScanResponse> scanReceipt(
            @Parameter(
                    description = "Last opp kvitteringsbilde som skal skannes i bakgrunnen",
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
        if (file.isEmpty()) {
            throw new IllegalArgumentException("The uploaded file is empty.");
        }

        // The frontend converts HEIC to JPEG before uploading, so only images get this far
        if (file.getContentType() == null || !file.getContentType().startsWith("image/")) {
            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Only image files can be scanned."
            );
        }

        try {
            ReceiptScan scan =
                    receiptScanService.submitScan(file, userId);

            return ResponseEntity
                    .status(HttpStatus.ACCEPTED)
                    .body(ScanResponse.from(scan));

        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read the uploaded file.");
        }
    }

    /** The user's scans, by default those still in progress or waiting for review. */
    @GetMapping("/scans")
    public ResponseEntity<List<ScanResponse>> getScans(
            @RequestParam(name = "status", required = false) List<ScanStatus> statuses,
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity.ok(
                receiptScanService.getScans(
                                userId,
                                statuses == null || statuses.isEmpty()
                                        ? ScanStatus.OPEN
                                        : statuses
                        )
                        .stream()
                        .map(ScanResponse::from)
                        .toList()
        );
    }

    @GetMapping("/scans/{scanId}")
    public ResponseEntity<ScanResponse> getScan(
            @PathVariable String scanId,
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity.ok(
                ScanResponse.from(
                        receiptScanService.getScan(scanId, userId)
                )
        );
    }

    /**
     * Saves the verified draft as a receipt. Submitting the same scan again returns the
     * receipt created the first time (200) instead of creating a duplicate.
     */
    @PostMapping("/scans/{scanId}/submit")
    public ResponseEntity<Receipt> submitScan(
            @PathVariable String scanId,
            @RequestBody ReceiptCreateDto dto,
            @RequestHeader("X-User-Id") Long userId
    ) {
        ReceiptScanService.SubmitResult result =
                receiptScanService.submit(
                        scanId,
                        userId,
                        convertToEntity(dto)
                );

        return ResponseEntity
                .status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(result.receipt());
    }

    @PostMapping("/scans/{scanId}/retry")
    public ResponseEntity<ScanResponse> retryScan(
            @PathVariable String scanId,
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(ScanResponse.from(
                        receiptScanService.retry(scanId, userId)
                ));
    }

    @DeleteMapping("/scans/{scanId}")
    public ResponseEntity<Void> discardScan(
            @PathVariable String scanId,
            @RequestHeader("X-User-Id") Long userId
    ) {
        receiptScanService.discard(scanId, userId);

        return ResponseEntity
                .noContent()
                .build();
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