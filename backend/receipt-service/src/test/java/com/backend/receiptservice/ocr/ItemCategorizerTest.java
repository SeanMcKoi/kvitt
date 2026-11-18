package com.backend.receiptservice.ocr;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class ItemCategorizerTest {

    private static final Pattern SEED_CATALOG_ROW =
            Pattern.compile("\\('(?:grocery|kiosk|wine)',\\s*'([^']+)',\\s*[\\d.]+,\\s*'([A-Z_]+)'");

    private static final Map<String, String> KNOWN_DIFFERENCES = Map.of(
            "FISKEBOLLER I BUESJONG", "FISH_AND_SEAFOOD",
            "KAFFE FILTERMALT 500G", "BEVERAGES"
    );

    private final ItemCategorizer categorizer = new ItemCategorizer();

    @Test
    void demoSeedItemsGetTheSeedCategoryApartFromKnownDifferences() throws IOException {
        Map<String, String> catalog = demoSeedCatalog();

        Map<String, String> expected = new LinkedHashMap<>(catalog);
        expected.putAll(KNOWN_DIFFERENCES);

        Map<String, String> categorized = new LinkedHashMap<>();
        catalog.keySet().forEach(name -> categorized.put(name, categorizer.categorize(name)));

        assertThat(catalog).hasSizeGreaterThan(60).containsKeys(KNOWN_DIFFERENCES.keySet().toArray(String[]::new));
        assertThat(categorized).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "PANT, DEPOSIT",
            "+ Pant, DEPOSIT",
            "FLASKEPANT, DEPOSIT",
            "'COCA-COLA 0,5L PANT', BEVERAGES",
            "TOMATSAUS BASILIKUM 500G, PANTRY",
            "BABYSPINAT 65G, FRUIT_AND_VEGETABLES",
            "OPPVASKSÅPE SITRON, HOUSEHOLD",
            "KATTEMAT LAKS 12X85G, PETS",
            "GR0VBRØD HJEMMEBAKT, BAKERY",
            "GRILLPØLSER 600G, MEAT_AND_POULTRY",
            "WIENERPØLSER 10STK, MEAT_AND_POULTRY",
            "PØLSEBRØD 8STK, BAKERY",
            "PØLSE I LOMPE, MEAT_AND_POULTRY",
            "YOGHURT MED JORDBÆR, DAIRY_AND_EGGS",
            "SMØRBRØD MED REKER, BAKERY",
            "'MUSSERENDE CAVA 0,75L', ALCOHOL",
            "SMASH 100G, SNACKS_AND_SWEETS"
    })
    void classifiesByProductTypeBeforeFlavour(String name, String expected) {
        assertThat(categorizer.categorize(name)).isEqualTo(expected);
    }

    @Test
    void blankOrUnknownNamesAreOther() {
        assertThat(categorizer.classify(null)).isEqualTo(ItemCategory.OTHER);
        assertThat(categorizer.classify("  ")).isEqualTo(ItemCategory.OTHER);
        assertThat(categorizer.classify("500G 2X")).isEqualTo(ItemCategory.OTHER);
        assertThat(categorizer.classify("XYZZY QWERTY")).isEqualTo(ItemCategory.OTHER);
    }

    private static Map<String, String> demoSeedCatalog() throws IOException {
        String sql = new ClassPathResource("db/migration/V5__seed_demo_receipts.sql")
                .getContentAsString(StandardCharsets.UTF_8);

        Map<String, String> catalog = new LinkedHashMap<>();
        Matcher row = SEED_CATALOG_ROW.matcher(sql);
        while (row.find()) {
            catalog.put(row.group(1), row.group(2));
        }
        return catalog;
    }
}
