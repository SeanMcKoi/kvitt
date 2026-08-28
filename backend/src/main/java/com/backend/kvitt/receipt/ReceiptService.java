package com.backend.kvitt.receipt;

import com.backend.kvitt.ocr.OcrResponse;
import com.backend.kvitt.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReceiptService {

    private final ReceiptRepository receiptRepository;

    public ReceiptService(ReceiptRepository receiptRepository) {
        this.receiptRepository = receiptRepository;
    }

    public List<Receipt> getAllReceipts() {
        return receiptRepository.findAll();
    }

    public Receipt saveReceipt(Receipt receipt) {
        return receiptRepository.save(receipt);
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

        /*
         * Receipt information
         */
        receipt.setStoreName(
                ocrResponse.merchant()
        );

        receipt.setReceiptDate(
                parseDate(ocrResponse.date())
        );

        if (ocrResponse.total() != null) {
            receipt.setTotalAmount(
                    BigDecimal.valueOf(
                            ocrResponse.total()
                    )
            );
        }

        receipt.setUser(user);

        /*
         * Receipt items
         */
        if (ocrResponse.items() != null) {

            for (ReceiptItem ocrItem : ocrResponse.items()) {

                if (ocrItem == null) {
                    continue;
                }

                if (ocrItem.getName() == null
                        || ocrItem.getName().isBlank()) {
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

                /*
                 * IMPORTANT:
                 *
                 * addItem() sets:
                 *
                 * item.receipt = receipt
                 *
                 * which is what populates receipt_id.
                 */
                receipt.addItem(item);
            }
        }

        /*
         * Persist receipt + all ReceiptItems.
         */
        Receipt saved =
                receiptRepository.save(receipt);

        /*
         * Force the persistence context to synchronize
         * with PostgreSQL before returning.
         */
        receiptRepository.flush();

        return saved;
    }

    private LocalDate parseDate(String date) {

        if (date == null || date.isBlank()) {
            return null;
        }

        try {

            if (date.matches(
                    "\\d{2}\\.\\d{2}\\.\\d{2}"
            )) {

                return LocalDate.parse(
                        date,
                        DateTimeFormatter.ofPattern(
                                "dd.MM.yy"
                        )
                );
            }

            if (date.matches(
                    "\\d{2}\\.\\d{2}\\.\\d{4}"
            )) {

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