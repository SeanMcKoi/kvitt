package com.backend.receiptservice.ocr.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DateParser {

    private static final Logger log = LoggerFactory.getLogger(DateParser.class);

    // Matches DD.MM.YY, DD.MM.YYYY, YYYY-MM-DD, DD-MM-YYYY
    private static final Pattern DATE_PATTERN = Pattern.compile(
            "(?:X\\s*)?\\b(\\d{1,4})[.,\\-\\/](\\d{1,2})[.,\\-\\/](\\d{2,4})\\b"
    );

    public LocalDate parse(String rawText) {
        if (rawText == null || rawText.isBlank()) return null;

        Matcher matcher = DATE_PATTERN.matcher(rawText);

        while (matcher.find()) {
            try {
                int p1 = Integer.parseInt(matcher.group(1));
                int p2 = Integer.parseInt(matcher.group(2));
                int p3 = Integer.parseInt(matcher.group(3));

                int day, month, year;

                // Handle YYYY-MM-DD vs DD-MM-YYYY / DD.MM.YY
                if (p1 > 1000) {
                    year = p1;
                    month = p2;
                    day = p3;
                } else {
                    day = p1;
                    month = p2;
                    year = p3 < 100 ? p3 + 2000 : p3;
                }

                if (month >= 1 && month <= 12 && day >= 1 && day <= 31) {
                    LocalDate date = LocalDate.of(year, month, day);
                    log.info("OCR DATE FOUND: {}", date);
                    return date;
                }
            } catch (Exception ignored) {}
        }

        log.warn("OCR DATE NOT FOUND");
        return null;
    }
}