package com.backend.receiptservice.receipt;

import com.backend.receiptservice.events.EventSender;
import com.backend.receiptservice.ocr.ItemCategorizer;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CategoryBackfillServiceTest {

    private final ReceiptRepository repository = mock(ReceiptRepository.class);
    private final EventSender eventSender = mock(EventSender.class);
    private final CategoryBackfillService service =
            new CategoryBackfillService(repository, eventSender, new ItemCategorizer());

    @Test
    void legacyCategoriesAreRenamedOrRecategorizedAndOnlyChangedReceiptsArePublished() {
        ReceiptItem legacyDairy = item("NORVEGIA 1KG", "DAIRY");
        ReceiptItem catchAll = item("BANANER", "GROCERIES");
        ReceiptItem missing = item("TOALETTPAPIR 8PK", null);
        ReceiptItem userChoice = item("SMASH 100G", "SNACKS_AND_SWEETS");
        Receipt legacy = receipt(legacyDairy, catchAll, missing, userChoice);

        Receipt current = receipt(item("TINE LETTMELK 1L", "DAIRY_AND_EGGS"));

        when(repository.findAll()).thenReturn(List.of(legacy, current));
        when(repository.save(any(Receipt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.backfill()).isEqualTo(1);

        assertThat(legacyDairy.getCategory()).isEqualTo("DAIRY_AND_EGGS");
        assertThat(catchAll.getCategory()).isEqualTo("FRUIT_AND_VEGETABLES");
        assertThat(missing.getCategory()).isEqualTo("HOUSEHOLD");
        assertThat(userChoice.getCategory()).isEqualTo("SNACKS_AND_SWEETS");
        verify(eventSender).publishReceiptUpdated(legacy);
        verify(eventSender, never()).publishReceiptUpdated(current);
        verify(repository, never()).save(current);
    }

    private static Receipt receipt(ReceiptItem... items) {
        Receipt receipt = new Receipt();
        receipt.setItems(new ArrayList<>(List.of(items)));
        return receipt;
    }

    private static ReceiptItem item(String name, String category) {
        ReceiptItem item = new ReceiptItem();
        item.setName(name);
        item.setCategory(category);
        item.setQuantity(BigDecimal.ONE);
        item.setPrice(BigDecimal.TEN);
        return item;
    }
}
