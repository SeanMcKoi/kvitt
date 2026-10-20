package com.backend.receiptservice.receipt;

import com.backend.receiptservice.events.EventSender;
import com.backend.receiptservice.ocr.ItemCategorizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReceiptService {

    private final ReceiptRepository receiptRepository;
    private final EventSender eventSender;
    private final ItemCategorizer itemCategorizer;

    @Transactional
    public Receipt createReceipt(Receipt receipt, Long userId) {

        receipt.setUserId(userId);

        attachItemsToReceipt(receipt);

        fillMissingCategories(receipt);

        calculateAndVerifyTotal(receipt);

        Receipt savedReceipt =
                receiptRepository.save(receipt);

        eventSender.publishReceiptCreated(savedReceipt);

        return savedReceipt;
    }

    @Transactional
    public Receipt updateReceipt(
            Long receiptId,
            Receipt updatedReceipt,
            Long userId
    ) {

        Receipt existingReceipt =
                getReceiptById(receiptId, userId);

        existingReceipt.setStoreName(
                updatedReceipt.getStoreName()
        );

        existingReceipt.setLocation(
                updatedReceipt.getLocation()
        );

        existingReceipt.setReceiptDate(
                updatedReceipt.getReceiptDate()
        );

        existingReceipt.getItems().clear();

        if (updatedReceipt.getItems() != null) {

            for (ReceiptItem item : updatedReceipt.getItems()) {

                item.setId(null);
                item.setReceipt(existingReceipt);

                existingReceipt.getItems().add(item);
            }
        }

        fillMissingCategories(existingReceipt);

        calculateAndVerifyTotal(existingReceipt);

        Receipt savedReceipt =
                receiptRepository.save(existingReceipt);

        eventSender.publishReceiptUpdated(savedReceipt);

        return savedReceipt;
    }

    @Transactional(readOnly = true)
    public Receipt getReceiptById(
            Long id,
            Long userId
    ) {

        Receipt receipt =
                receiptRepository.findById(id)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        NOT_FOUND,
                                        "Receipt not found"
                                )
                        );

        if (!receipt.getUserId().equals(userId)) {
            throw new ResponseStatusException(
                    NOT_FOUND,
                    "Receipt not found"
            );
        }

        return receipt;
    }

    @Transactional(readOnly = true)
    public List<Receipt> getReceiptsByUserId(Long userId) {

        return receiptRepository.findByUserId(userId);
    }

    @Transactional
    public void deleteReceipt(
            Long receiptId,
            Long userId
    ) {

        Receipt receipt =
                getReceiptById(receiptId, userId);

        receiptRepository.delete(receipt);

        log.info(
                "Deleted receipt #{} belonging to user #{}",
                receiptId,
                userId
        );

        eventSender.publishReceiptDeleted(
                receiptId,
                userId
        );
    }

    /**
     * Safety net for items that arrive without a category (for example a manually created
     * receipt, or a client that does not send one). A category that is already present is
     * never touched, so a user's correction is preserved on create and on update.
     */
    private void fillMissingCategories(Receipt receipt) {

        if (receipt.getItems() == null) {
            return;
        }

        for (ReceiptItem item : receipt.getItems()) {
            if (item.getCategory() == null || item.getCategory().isBlank()) {
                item.setCategory(itemCategorizer.categorize(item.getName()));
            }
        }
    }

    private void attachItemsToReceipt(Receipt receipt) {

        if (receipt.getItems() == null) {
            return;
        }

        for (ReceiptItem item : receipt.getItems()) {
            item.setReceipt(receipt);
        }
    }

    private void calculateAndVerifyTotal(
            Receipt receipt
    ) {

        BigDecimal receiptTotal =
                receipt.getTotalAmount() != null
                        ? receipt.getTotalAmount()
                        : BigDecimal.ZERO;

        BigDecimal calculatedTotal =
                BigDecimal.ZERO;

        if (receipt.getItems() != null) {

            for (ReceiptItem item : receipt.getItems()) {

                BigDecimal quantity =
                        item.getQuantity() != null
                                ? item.getQuantity()
                                : BigDecimal.ONE;

                BigDecimal price =
                        item.getPrice() != null
                                ? item.getPrice()
                                : BigDecimal.ZERO;

                calculatedTotal =
                        calculatedTotal.add(
                                price.multiply(quantity)
                        );
            }
        }

        if (
                calculatedTotal.compareTo(receiptTotal) == 0
                        && receiptTotal.compareTo(BigDecimal.ZERO) > 0
        ) {

            receipt.setIsVerified(true);
            receipt.setTotalAmount(
                    calculatedTotal
            );

            log.info(
                    "CHECKSUM MATCH: calculated={} receipt={}",
                    calculatedTotal,
                    receiptTotal
            );

        } else {

            receipt.setIsVerified(false);

            if (
                    receiptTotal.compareTo(
                            BigDecimal.ZERO
                    ) > 0
            ) {

                receipt.setTotalAmount(
                        receiptTotal
                );

            } else {

                receipt.setTotalAmount(
                        calculatedTotal
                );
            }

            log.warn(
                    "CHECKSUM MISMATCH: calculated={} receipt={}",
                    calculatedTotal,
                    receiptTotal
            );
        }
    }
}