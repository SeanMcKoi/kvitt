package com.backend.receiptservice.ocr.parser;

import com.backend.receiptservice.ocr.OcrPatterns;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;

public class LocationParser {

    private static final Logger log =
            LoggerFactory.getLogger(LocationParser.class);

    private static final List<String> MERCHANTS = List.of(
            "KIWI",
            "REMA 1000",
            "REMA",
            "MENY",
            "COOP MEGA",
            "COOP",
            "BUNNPRIS",
            "EUROPRIS",
            "SPAR",
            "JOKER",
            "EXTRA",
            "INNOM"
    );

    public String parse(String text) {

        String[] lines = text.split("\\R");

        // First try street + house number.
        for (String rawLine : lines) {

            String line = rawLine.trim();

            if (shouldIgnore(line)) {
                continue;
            }

            String cleaned = clean(line);

            Matcher matcher =
                    OcrPatterns.ADDRESS.matcher(cleaned);

            if (matcher.find()) {

                String street =
                        matcher.group(1)
                                .replaceAll("\\s+", " ")
                                .trim();

                String number =
                        matcher.group(2).trim();

                String location =
                        street + " " + number;

                if (isValid(location)) {
                    log.info(
                            "OCR LOCATION FOUND: {}",
                            location
                    );

                    return location;
                }
            }
        }

        // Then try street without house number.
        for (String rawLine : lines) {

            String line = rawLine.trim();

            if (shouldIgnore(line)) {
                continue;
            }

            String cleaned = clean(line);

            Matcher matcher =
                    OcrPatterns.STREET.matcher(cleaned);

            if (matcher.find()) {

                String location =
                        matcher.group(1)
                                .replaceAll("\\s+", " ")
                                .trim();

                if (isValid(location)) {
                    log.info(
                            "OCR LOCATION FOUND: {}",
                            location
                    );

                    return location;
                }
            }
        }

        log.warn("OCR LOCATION NOT FOUND");

        return null;
    }

    private boolean shouldIgnore(String line) {

        if (line.isBlank()) {
            return true;
        }

        if (isLocationExcluded(line)) {
            return true;
        }

        return OcrPatterns.AMOUNT.matcher(line).find();
    }

    private boolean isLocationExcluded(String line) {

        String upper =
                line.toUpperCase(Locale.ROOT);

        for (String merchant : MERCHANTS) {
            if (upper.contains(merchant)) {
                return true;
            }
        }

        return upper.contains("TRUMF")
                || upper.contains("BANK")
                || upper.contains("BETALING")
                || upper.contains("KASSE")
                || upper.contains("KVITT")
                || upper.contains("SERIENR")
                || upper.contains("OPERNR")
                || upper.contains("MVA")
                || upper.contains("ORG.NR")
                || upper.contains("SUM")
                || upper.contains("VARE")
                || upper.contains("GRUNNLAG")
                || upper.contains("SUBTOTA")
                || upper.contains("SUBTOTAL")
                || upper.contains("FORETAKSREGISTERET")
                || upper.contains("SALGSKVITTERING");
    }

    private String clean(String line) {

        return line
                .replaceAll(
                        "^[^A-Za-zÆØÅæøå]+",
                        ""
                )
                .replaceAll(
                        "[^A-Za-zÆØÅæøå0-9 .:'\\-]+",
                        " "
                )
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean isValid(String location) {

        if (location == null || location.isBlank()) {
            return false;
        }

        if (location.length() < 5) {
            return false;
        }

        if (!location.matches(
                ".*[A-Za-zÆØÅæøå].*"
        )) {
            return false;
        }

        return location.matches(
                "(?i).*?(VEIEN|GATA|GATE|GANGEN)" +
                        "(\\s+\\d{1,4}[A-Za-z]?)?$"
        );
    }
}