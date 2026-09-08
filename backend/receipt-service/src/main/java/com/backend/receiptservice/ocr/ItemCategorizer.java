package com.backend.receiptservice.ocr;

import java.util.Locale;

// WORK IN PROGRESS
public class ItemCategorizer {

    public String categorize(String itemName) {

        String name =
                itemName.toUpperCase(Locale.ROOT);

        if (containsAny(
                name,
                "FISK",
                "LAKS",
                "GRATENG",
                "FISH",
                "KAVIAR"
        )) {
            return "FISH";
        }

        if (containsAny(
                name,
                "OST",
                "PHILADELPHIA",
                "MELK",
                "YOGHURT",
                "SMØR"
        )) {
            return "DAIRY";
        }

        if (containsAny(
                name,
                "HAMBURGER",
                "KJØTT",
                "KJOTT",
                "PØLSE",
                "KYLLING",
                "BEEF",
                "BACON"
        )) {
            return "MEAT";
        }

        if (containsAny(
                name,
                "BRØD",
                "BROD",
                "BAKERI",
                "BOLLE"
        )) {
            return "BAKERY";
        }

        if (containsAny(
                name,
                "ØL",
                "VIN",
                "BEER"
        )) {
            return "ALCOHOL";
        }

        return "GROCERIES";
    }

    private boolean containsAny(
            String text,
            String... values
    ) {
        for (String value : values) {
            if (text.contains(value)) {
                return true;
            }
        }

        return false;
    }
}