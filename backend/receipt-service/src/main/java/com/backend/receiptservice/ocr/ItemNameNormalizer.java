package com.backend.receiptservice.ocr;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

final class ItemNameNormalizer {

    private static final Pattern ZERO_BETWEEN_LETTERS = Pattern.compile("(?<=\\p{L})0(?=\\p{L})");

    // 150G, 500GR, 2KG, 5L, 33CL, 4PK, 6X ... and X6
    private static final Pattern SIZE_OR_QUANTITY =
            Pattern.compile("^(?:\\d+(?:G|GR|KG|L|DL|CL|ML|STK|PK|X)|X\\d+)$");

    private ItemNameNormalizer() {
    }

    static List<String> tokenize(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            return List.of();
        }

        String text = Normalizer.normalize(rawName, Normalizer.Form.NFC)
                .toUpperCase(Locale.ROOT)
                .replace('Ö', 'Ø')
                .replace('Ä', 'Æ');

        StringBuilder spaced = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            spaced.append(Character.isLetterOrDigit(c) ? c : ' ');
        }

        List<String> tokens = new ArrayList<>();
        for (String part : spaced.toString().trim().split("\\s+")) {
            String token = ZERO_BETWEEN_LETTERS.matcher(part).replaceAll("O");
            if (token.length() < 2 || !containsLetter(token) || SIZE_OR_QUANTITY.matcher(token).matches()) {
                continue;
            }
            tokens.add(token);
        }
        return tokens;
    }

    private static boolean containsLetter(String token) {
        for (int i = 0; i < token.length(); i++) {
            if (Character.isLetter(token.charAt(i))) {
                return true;
            }
        }
        return false;
    }
}
