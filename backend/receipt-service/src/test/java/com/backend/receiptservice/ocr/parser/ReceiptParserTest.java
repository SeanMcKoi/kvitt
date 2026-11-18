package com.backend.receiptservice.ocr.parser;

import com.backend.receiptservice.ocr.ItemCategorizer;
import com.backend.receiptservice.ocr.ReceiptParsingException;
import com.backend.receiptservice.ocr.model.OcrResponse;
import com.backend.receiptservice.ocr.strategy.DefaultReceiptStrategy;
import com.backend.receiptservice.ocr.strategy.NorgesGruppenStrategy;
import com.backend.receiptservice.ocr.strategy.Rema1000Strategy;
import com.backend.receiptservice.receipt.ReceiptItem;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReceiptParserTest {

    private final ItemCategorizer categorizer = new ItemCategorizer();
    private final DefaultReceiptStrategy defaultStrategy = new DefaultReceiptStrategy(categorizer);
    private final ReceiptParser parser = new ReceiptParser(
            List.of(defaultStrategy, new Rema1000Strategy(categorizer), new NorgesGruppenStrategy(categorizer)),
            defaultStrategy
    );

    @Test
    void kiwiReceiptKeepsDepositAsItsOwnLine() {
        OcrResponse response = parser.parse("""
                KIWI 512 SOLLI
                Org.nr 912345678
                18.10.26 14:32 Opernr 3 Serienr 1234
                TINE LETTMELK 1L 15% 22,90
                GROVBRØD HJEMMEBAKT 750G 15% 39,90
                COCA-COLA ZERO 1,5L 25% 32,90
                + PANT 25% 3,00
                Sum 4 varer 98,70
                BANK 98,70
                """);

        assertThat(response.merchant()).isEqualTo("KIWI");
        assertThat(response.location()).isEqualTo("SOLLI");
        assertThat(response.receiptDate()).isEqualTo(LocalDate.of(2026, 10, 18));
        assertThat(response.total()).isEqualByComparingTo("98.70");
        assertThat(lines(response)).containsExactly(
                "TINE LETTMELK 1L 22.90 DAIRY_AND_EGGS",
                "GROVBRØD HJEMMEBAKT 750G 39.90 BAKERY",
                "COCA-COLA ZERO 1,5L 32.90 BEVERAGES",
                "+ Pant 3.00 DEPOSIT"
        );
        assertThat(response.warnings()).isEmpty();
    }

    @Test
    void remaReceiptIsReadUntilTheItemCount() {
        OcrResponse response = parser.parse("""
                REMA 1000
                GRÜNERLØKKA
                Thorvald Meyers gate 50
                Kasse 2 Kvittering 4521
                TINE LETTMELK 1L 15% 22,90
                NORVEGIA 1KG 15% 129,90
                PANT 25% 3,00
                Sum 3 varer 155,80
                BANK: 155,80
                Dato 2026-10-18 13:05
                """);

        assertThat(response.merchant()).isEqualTo("REMA 1000");
        assertThat(response.location()).isEqualTo("Thorvald Meyers gate 50");
        assertThat(response.receiptDate()).isEqualTo(LocalDate.of(2026, 10, 18));
        assertThat(response.total()).isEqualByComparingTo("155.80");
        assertThat(lines(response)).containsExactly(
                "TINE LETTMELK 1L 22.90 DAIRY_AND_EGGS",
                "NORVEGIA 1KG 129.90 DAIRY_AND_EGGS",
                "PANT 3.00 DEPOSIT"
        );
    }

    @Test
    void ocrMisreadOfRemaStillPicksTheRemaStrategy() {
        OcrResponse response = parser.parse("""
                SEMA 1000
                Kasse 1
                BANANER 23,60
                BANK 23,60
                """);

        assertThat(response.merchant()).isEqualTo("REMA 1000");
        assertThat(lines(response)).containsExactly("BANANER 23.60 FRUIT_AND_VEGETABLES");
    }

    @Test
    void otherStoresUseTheDefaultStrategyAndFoldDepositIntoTheBottle() {
        OcrResponse response = parser.parse("""
                COOP EXTRA LILLESTRØM
                Storgata 5
                Org.nr 987654321
                PEPSI MAX 0,5L 22,90
                PANT 2,00
                STEARINLYS 10PK 49,90
                TOTAL 74,80
                05.11.2026
                """);

        assertThat(response.merchant()).isEqualTo("COOP EXTRA");
        assertThat(response.location()).isEqualTo("Storgata 5");
        assertThat(response.receiptDate()).isEqualTo(LocalDate.of(2026, 11, 5));
        assertThat(response.total()).isEqualByComparingTo("74.80");
        assertThat(lines(response)).containsExactly(
                "PEPSI MAX 0,5L 24.90 BEVERAGES",
                "STEARINLYS 10PK 49.90 OTHER"
        );
    }

    @Test
    void missingFieldsBecomeWarnings() {
        OcrResponse response = parser.parse("noe helt annet");

        assertThat(response.merchant()).isNull();
        assertThat(response.items()).isEmpty();
        assertThat(response.warnings()).hasSize(5);
    }

    @Test
    void emptyTextIsRejected() {
        assertThatThrownBy(() -> parser.parse(" ")).isInstanceOf(ReceiptParsingException.class);
    }

    @Test
    void datesAreReadInNorwegianAndIsoOrder() {
        DateParser dates = new DateParser();

        assertThat(dates.parse("Dato 05.11.26")).isEqualTo(LocalDate.of(2026, 11, 5));
        assertThat(dates.parse("2026-11-05 12:00")).isEqualTo(LocalDate.of(2026, 11, 5));
        assertThat(dates.parse("Kl 12:00 99.99.99")).isNull();
    }

    @Test
    void addressesAreFoundWithCompoundOrSeparateStreetWordsOnTheirOwnLine() {
        LocationParser locations = new LocationParser();

        assertThat(locations.parse("KIWI\nMarkveien 35B\n0554 Oslo")).isEqualTo("Markveien 35B");
        assertThat(locations.parse("MENY\nKirkeveien 64\n")).isEqualTo("Kirkeveien 64");
        assertThat(locations.parse("BUNNPRIS\nMoldegata 12")).isEqualTo("Moldegata 12");
        assertThat(locations.parse("JOKER\nTorggata 3")).isEqualTo("Torggata 3");
        assertThat(locations.parse("EXTRA\nSkippergata")).isNull();
        assertThat(locations.parse("Fredrik Stangs gate 5")).isEqualTo("Fredrik Stangs gate 5");
    }

    private static List<String> lines(OcrResponse response) {
        return response.items().stream().map(ReceiptParserTest::line).toList();
    }

    private static String line(ReceiptItem item) {
        return item.getName() + " " + item.getPrice().toPlainString() + " " + item.getCategory();
    }
}
