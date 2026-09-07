package com.backend.kvitt.receipt;

import com.backend.kvitt.ocr.OcrResponse;
import com.backend.kvitt.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReceiptService {

    private final ReceiptRepository receiptRepository;

    public ReceiptService(
            ReceiptRepository receiptRepository
    ) {
        this.receiptRepository = receiptRepository;
    }

    public List<Receipt> getAllReceipts() {
        return receiptRepository.findAll();
    }

    public List<Receipt> getReceiptsForUser(Long userId) {
        return receiptRepository.findByUserId(userId);
    }

    public Receipt getReceipt(Long id) {
        return receiptRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Receipt not found: " + id
                        )
                );
    }


    @Transactional
    public Receipt createManualReceipt(
            CreateReceiptRequest request,
            User user
    ) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Receipt request cannot be null"
            );
        }

        if (user == null) {
            throw new IllegalArgumentException(
                    "User cannot be null"
            );
        }

        Receipt receipt = new Receipt();

        receipt.setStoreName(
                request.storeName()
        );

        receipt.setReceiptDate(
                request.receiptDate() != null
                        ? LocalDate.parse(
                        request.receiptDate()
                )
                        : LocalDate.now()
        );

        receipt.setTotalAmount(
                request.totalAmount()
        );

        receipt.setUser(user);

        if (request.items() != null) {

            for (
                    CreateReceiptItemRequest itemRequest
                    : request.items()
            ) {

                if (itemRequest == null) {
                    continue;
                }

                if (
                        itemRequest.name() == null
                                || itemRequest.name().isBlank()
                ) {
                    continue;
                }

                ReceiptItem item = new ReceiptItem();

                item.setName(
                        itemRequest.name()
                );

                item.setQuantity(
                        itemRequest.quantity()
                );

                item.setPrice(
                        itemRequest.price()
                );

                receipt.addItem(item);
            }
        }

        Receipt saved =
                receiptRepository.save(receipt);

        receiptRepository.flush();

        return saved;
    }

    @Transactional
    public void deleteReceipt(
            Long receiptId,
            User user
    ) {
        if (receiptId == null) {
            throw new IllegalArgumentException(
                    "Receipt ID cannot be null"
            );
        }

        if (user == null) {
            throw new IllegalArgumentException(
                    "User cannot be null"
            );
        }

        Receipt receipt = receiptRepository.findById(receiptId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Receipt not found"
                        )
                );

        if (!receipt.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot delete this receipt"
            );
        }

        receiptRepository.delete(receipt);
    }

    @Transactional
    public Receipt saveFromOcr(
            OcrResponse ocrResponse,
            User user
    ) {

        if (ocrResponse == null) {
            throw new IllegalArgumentException(
                    "OCR response cannot be null"
            );
        }

        if (user == null) {
            throw new IllegalArgumentException(
                    "User cannot be null"
            );
        }

        Receipt receipt = new Receipt();

        receipt.setStoreName(
                ocrResponse.merchant()
        );

        receipt.setReceiptDate(
                parseDate(
                        ocrResponse.date()
                )
        );

        if (ocrResponse.total() != null) {
            receipt.setTotalAmount(
                    BigDecimal.valueOf(
                            ocrResponse.total()
                    )
            );
        }

        receipt.setUser(user);

        if (ocrResponse.items() != null) {

            for (
                    ReceiptItem ocrItem
                    : ocrResponse.items()
            ) {

                if (ocrItem == null) {
                    continue;
                }

                if (
                        ocrItem.getName() == null
                                || ocrItem.getName().isBlank()
                ) {
                    continue;
                }

                ReceiptItem item = new ReceiptItem();

                item.setName(
                        ocrItem.getName()
                );

                item.setQuantity(
                        ocrItem.getQuantity() != null
                                ? ocrItem.getQuantity()
                                : BigDecimal.ONE
                );

                item.setPrice(
                        ocrItem.getPrice()
                );

                receipt.addItem(item);
            }
        }

        Receipt saved =
                receiptRepository.save(receipt);

        receiptRepository.flush();

        return saved;
    }

    private LocalDate parseDate(
            String date
    ) {

        if (
                date == null
                        || date.isBlank()
        ) {
            return null;
        }

        try {

            if (
                    date.matches(
                            "\\d{2}\\.\\d{2}\\.\\d{2}"
                    )
            ) {

                return LocalDate.parse(
                        date,
                        DateTimeFormatter.ofPattern(
                                "dd.MM.yy"
                        )
                );
            }

            if (
                    date.matches(
                            "\\d{2}\\.\\d{2}\\.\\d{4}"
                    )
            ) {

                return LocalDate.parse(
                        date,
                        DateTimeFormatter.ofPattern(
                                "dd.MM.yyyy"
                        )
                );
            }

        } catch (Exception ignored) {
            // Invalid OCR date -> null
        }

        return null;
    }
}