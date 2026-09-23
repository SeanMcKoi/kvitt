package com.backend.receiptservice.ocr.parser;

import com.backend.receiptservice.ocr.OcrPatterns;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.regex.Matcher;

public class DateParser {

    private static final Logger log =
            LoggerFactory.getLogger(DateParser.class);

    public LocalDate parse(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return null;
        }

        String text = rawText.replaceAll("(\\d{1,2})[.,:](\\d{1,2})[.,:](\\d{2,4})", "$1.$2.$3");

        Matcher normalMatcher =
                OcrPatterns.NORMAL_DATE.matcher(text);

        if (normalMatcher.find()) {

            int day =
                    Integer.parseInt(normalMatcher.group(1));

            int month =
                    Integer.parseInt(normalMatcher.group(2));

            int year =
                    Integer.parseInt(normalMatcher.group(3));

            if (year < 100) {
                year += 2000;
            }

            LocalDate date =
                    createDate(day, month, year);

            if (date != null) {
                log.info("OCR NORMAL DATE FOUND: {}", date);
                return date;
            }
        }

        Matcher dateTimeMatcher =
                OcrPatterns.DATE_BEFORE_TIME.matcher(text);

        if (dateTimeMatcher.find()) {

            String candidate =
                    dateTimeMatcher.group(1);

            log.info(
                    "OCR DATE+TIME CANDIDATE: {}",
                    candidate
            );

            LocalDate date =
                    parseCompactDate(candidate);

            if (date != null) {

                log.info(
                        "OCR DATE RECOVERED: {} -> {}",
                        candidate,
                        date
                );

                return date;
            }
        }

        Matcher compactMatcher =
                OcrPatterns.COMPACT_DATE.matcher(text);

        while (compactMatcher.find()) {

            String candidate =
                    compactMatcher.group(1);

            LocalDate date =
                    parseCompactDate(candidate);

            if (date != null) {

                log.info(
                        "OCR COMPACT DATE RECOVERED: {} -> {}",
                        candidate,
                        date
                );

                return date;
            }
        }

        log.warn("OCR DATE NOT FOUND");

        return null;
    }

    private LocalDate parseCompactDate(String candidate) {

        if (candidate == null || candidate.isBlank()) {
            return null;
        }

        String digits =
                candidate.replaceAll("\\D", "");

        if (digits.length() == 6) {
            return tryDdMmYy(digits);
        }

        if (digits.length() == 8) {

            LocalDate directDate =
                    tryDdMmYyyy(digits);

            if (directDate != null) {
                return directDate;
            }

            String day = digits.substring(0, 2);
            String year = digits.substring(6, 8);
            String middle = digits.substring(2, 6);

            for (int i = 0; i < middle.length(); i++) {

                for (int j = i + 1; j < middle.length(); j++) {

                    String month =
                            "" + middle.charAt(i)
                                    + middle.charAt(j);

                    LocalDate date =
                            tryDdMmYy(
                                    day + month + year
                            );

                    if (date != null) {
                        return date;
                    }
                }
            }
        }

        if (digits.length() == 7) {

            for (int remove = 0;
                 remove < digits.length();
                 remove++) {

                String recovered =
                        digits.substring(0, remove)
                                + digits.substring(remove + 1);

                LocalDate date =
                        tryDdMmYy(recovered);

                if (date != null) {
                    return date;
                }
            }
        }

        if (digits.length() > 8) {
            return findDdMmYySubsequence(digits);
        }

        return null;
    }

    private LocalDate findDdMmYySubsequence(
            String digits
    ) {
        return findDdMmYySubsequence(
                digits,
                0,
                new StringBuilder()
        );
    }

    private LocalDate findDdMmYySubsequence(
            String digits,
            int index,
            StringBuilder selected
    ) {

        if (selected.length() == 6) {
            return tryDdMmYy(
                    selected.toString()
            );
        }

        if (index >= digits.length()) {
            return null;
        }

        selected.append(
                digits.charAt(index)
        );

        LocalDate result =
                findDdMmYySubsequence(
                        digits,
                        index + 1,
                        selected
                );

        if (result != null) {
            return result;
        }

        selected.deleteCharAt(
                selected.length() - 1
        );

        return findDdMmYySubsequence(
                digits,
                index + 1,
                selected
        );
    }

    private LocalDate tryDdMmYy(String value) {

        if (value == null || value.length() != 6) {
            return null;
        }

        try {

            int day =
                    Integer.parseInt(
                            value.substring(0, 2)
                    );

            int month =
                    Integer.parseInt(
                            value.substring(2, 4)
                    );

            int year =
                    Integer.parseInt(
                            value.substring(4, 6)
                    ) + 2000;

            return createDate(
                    day,
                    month,
                    year
            );

        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDate tryDdMmYyyy(String value) {

        if (value == null || value.length() != 8) {
            return null;
        }

        try {

            int day =
                    Integer.parseInt(
                            value.substring(0, 2)
                    );

            int month =
                    Integer.parseInt(
                            value.substring(2, 4)
                    );

            int year =
                    Integer.parseInt(
                            value.substring(4, 8)
                    );

            return createDate(
                    day,
                    month,
                    year
            );

        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDate createDate(
            int day,
            int month,
            int year
    ) {
        try {
            return LocalDate.of(
                    year,
                    month,
                    day
            );
        } catch (DateTimeException e) {
            return null;
        }
    }
}