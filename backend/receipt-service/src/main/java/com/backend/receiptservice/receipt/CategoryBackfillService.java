package com.backend.receiptservice.receipt;

import com.backend.receiptservice.events.EventSender;
import com.backend.receiptservice.ocr.ItemCategorizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Objects;

@Service
public class CategoryBackfillService {

    private static final Logger log = LoggerFactory.getLogger(CategoryBackfillService.class);

    private static final String LEGACY_CATCH_ALL = "GROCERIES";

    private static final Map<String, String> LEGACY_RENAMES = Map.of(
            "FISH", "FISH_AND_SEAFOOD",
            "DAIRY", "DAIRY_AND_EGGS",
            "MEAT", "MEAT_AND_POULTRY"
    );

    private final ReceiptRepository receiptRepository;
    private final EventSender eventSender;
    private final ItemCategorizer itemCategorizer;

    public CategoryBackfillService(
            ReceiptRepository receiptRepository,
            EventSender eventSender,
            ItemCategorizer itemCategorizer
    ) {
        this.receiptRepository = receiptRepository;
        this.eventSender = eventSender;
        this.itemCategorizer = itemCategorizer;
    }

    /** Returns the number of receipts that were changed (and re-published). */
    @Transactional
    public int backfill() {

        int changedReceipts = 0;

        for (Receipt receipt : receiptRepository.findAll()) {

            if (!updateItemCategories(receipt)) {
                continue;
            }

            Receipt saved = receiptRepository.save(receipt);
            eventSender.publishReceiptUpdated(saved);
            changedReceipts++;
        }

        log.info("Category backfill finished: {} receipt(s) updated", changedReceipts);
        return changedReceipts;
    }

    private boolean updateItemCategories(Receipt receipt) {

        boolean changed = false;

        if (receipt.getItems() == null) {
            return false;
        }

        for (ReceiptItem item : receipt.getItems()) {

            String current = item.getCategory();
            String target = targetCategory(item, current);

            if (!Objects.equals(current, target)) {
                item.setCategory(target);
                changed = true;
            }
        }

        return changed;
    }

    private String targetCategory(ReceiptItem item, String current) {

        if (current == null || current.isBlank() || LEGACY_CATCH_ALL.equals(current)) {
            return itemCategorizer.categorize(item.getName());
        }

        return LEGACY_RENAMES.getOrDefault(current, current);
    }
}
