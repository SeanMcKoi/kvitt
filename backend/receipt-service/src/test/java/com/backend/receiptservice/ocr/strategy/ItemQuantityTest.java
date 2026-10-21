package com.backend.receiptservice.ocr.strategy;

import com.backend.receiptservice.ocr.ItemCategorizer;
import com.backend.receiptservice.receipt.ReceiptItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ItemQuantityTest {

    private final ItemCategorizer categorizer = new ItemCategorizer();

    @Test
    void norgesGruppenReadsCountLineAsQuantityAndUnitPrice() {

        List<ReceiptItem> items = new NorgesGruppenStrategy(categorizer).parse("""
                Kvitt:4471                     OperNr:014
                FARRIS NATURELL 1,5L        15%      74,70
                  3 X 24,90
                + PANT                      25%       9,00
                SUM 4 varer                         83,70
                """, "KIWI").items();

        assertThat(items).hasSize(2);
        assertItem(items.get(0), "FARRIS NATURELL 1,5L", "3", "24.90");
        assertItem(items.get(1), "+ Pant", "1", "9.00");
    }

    @Test
    void norgesGruppenDoesNotTreatPackSizeAsQuantity() {

        List<ReceiptItem> items = new NorgesGruppenStrategy(categorizer).parse("""
                Kvitt:4471                     OperNr:014
                EGG 12STK FRITTGÅENDE       15%      54,90
                HANSA PILSNER 6X0,5L        25%     149,90
                KVIKK LUNSJ 6PK             15%      49,90
                SUM 3 varer                        254,70
                """, "KIWI").items();

        assertThat(items).hasSize(3);
        assertItem(items.get(0), "EGG 12STK FRITTGÅENDE", "1", "54.90");
        assertItem(items.get(1), "HANSA PILSNER 6X0,5L", "1", "149.90");
        assertItem(items.get(2), "KVIKK LUNSJ 6PK", "1", "49.90");
    }

    @Test
    void rema1000ReadsCountLineAsQuantityAndUnitPrice() {

        List<ReceiptItem> items = new Rema1000Strategy(categorizer).parse("""
                Kasse 3
                KNUSTE TOMATER 400G         15%      23,80
                  2 X 11,90
                VARER 2
                """, "REMA 1000").items();

        assertThat(items).hasSize(1);
        assertItem(items.get(0), "KNUSTE TOMATER 400G", "2", "11.90");
    }

    @Test
    void defaultParserReadsCountLineAndKeepsPantSeparate() {

        List<ReceiptItem> items = new DefaultReceiptStrategy(categorizer).parse("""
                COCA-COLA 0,5L                       59,70
                  3 X 19,90
                + PANT                                6,00
                SUM 3 varer                         65,70
                """, null).items();

        assertThat(items).hasSize(2);
        assertItem(items.get(0), "COCA-COLA 0,5L", "3", "19.90");
        assertItem(items.get(1), "+ Pant", "1", "6.00");
    }

    @Test
    void countLineThatDoesNotAddUpLeavesItemUnchanged() {

        // OCR misread the unit price: 3 x 24,00 is not 74,70, so the line total is kept
        List<ReceiptItem> items = new NorgesGruppenStrategy(categorizer).parse("""
                Kvitt:4471                     OperNr:014
                FARRIS NATURELL 1,5L        15%      74,70
                  3 X 24,00
                SUM 3 varer                         74,70
                """, "KIWI").items();

        assertThat(items).hasSize(1);
        assertItem(items.get(0), "FARRIS NATURELL 1,5L", "1", "74.70");
    }

    private static void assertItem(ReceiptItem item, String name, String quantity, String price) {
        assertThat(item.getName()).isEqualTo(name);
        assertThat(item.getQuantity()).isEqualByComparingTo(new BigDecimal(quantity));
        assertThat(item.getPrice()).isEqualByComparingTo(new BigDecimal(price));
    }
}
