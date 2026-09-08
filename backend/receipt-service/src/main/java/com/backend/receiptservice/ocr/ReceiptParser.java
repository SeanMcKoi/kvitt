package com.backend.receiptservice.ocr;

import com.backend.receiptservice.receipt.ReceiptItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ReceiptParser {

    private static final Logger log =
            LoggerFactory.getLogger(ReceiptParser.class);

    /*
     * ============================================================
     * DATE PATTERNS
     * ============================================================
     */

    private static final Pattern NORMAL_DATE_PATTERN =
            Pattern.compile(
                    "\\b(\\d{1,2})\\s*[.\\-/]\\s*(\\d{1,2})\\s*[.\\-/]\\s*(\\d{2}|\\d{4})\\b"
            );

    private static final Pattern DATE_BEFORE_TIME_PATTERN =
            Pattern.compile(
                    "\\b([0-9]{6,10})\\s+(?:[0-9]{1,2}:[0-9]{2})"
            );

    private static final Pattern COMPACT_DATE_PATTERN =
            Pattern.compile("\\b(\\d{6,10})\\b");

    /*
     * ============================================================
     * TOTAL / AMOUNT PATTERNS
     * ============================================================
     */

    private static final Pattern SUM_TOTAL_PATTERN =
            Pattern.compile(
                    "(?i)sum\\s+\\d+\\s+varer\\s+([0-9]{1,5}(?:[ .]\\d{3})*\\s*[,.]\\s*\\d{2})"
            );

    private static final Pattern BANK_TOTAL_PATTERN =
            Pattern.compile(
                    "(?i)bank\\s*[^0-9]{0,10}([0-9]{1,5}(?:[ .]\\d{3})*\\s*[,.]\\s*\\d{2})"
            );

    private static final Pattern AMOUNT_PATTERN =
            Pattern.compile(
                    "(\\d{1,5}(?:[ .]\\d{3})*\\s*[,.]\\s*\\d{2})"
            );

    /*
     * ============================================================
     * LOCATION PATTERNS
     * ============================================================
     */

    private static final Pattern ADDRESS_PATTERN =
            Pattern.compile(
                    "(?i)\\b([A-Za-zÆØÅæøå][A-Za-zÆØÅæøå .'-]*" +
                            "(?:VEIEN|GATA|GATE))" +
                            "\\s*[:,-]?\\s*" +
                            "(\\d{1,4}[A-Za-z]?)\\b"
            );

    private static final Pattern STREET_PATTERN =
            Pattern.compile(
                    "(?i)\\b([A-Za-zÆØÅæøå][A-Za-zÆØÅæøå .'-]*" +
                            "(?:VEIEN|GATA|GATE))\\b"
            );

    /*
     * ============================================================
     * MERCHANTS
     * ============================================================
     */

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
            "EXTRA"
    );

    /*
     * ============================================================
     * PARSE
     * ============================================================
     */

    public OcrResponse parse(String rawText) {

        log.info(
                "========== START RECEIPT PARSING =========="
        );

        if (rawText == null || rawText.isBlank()) {
            throw new ReceiptParsingException(
                    "OCR returnerte ingen tekst."
            );
        }

        String normalizedText =
                normalize(rawText);

        String merchant =
                parseMerchant(normalizedText);

        String location =
                parseLocation(normalizedText);

        LocalDate receiptDate =
                parseReceiptDate(normalizedText);

        BigDecimal total =
                parseTotal(normalizedText);

        List<ReceiptItem> items =
                parseItems(normalizedText);

        List<String> warnings =
                new ArrayList<>();

        /*
         * OCR skal ikke feile bare fordi enkelte
         * felt ikke kunne leses.
         */

        if (merchant == null) {
            warnings.add(
                    "Kunne ikke finne butikk."
            );
        }

        if (location == null) {
            warnings.add(
                    "Kunne ikke finne lokasjon."
            );
        }

        if (receiptDate == null) {
            warnings.add(
                    "Kunne ikke finne dato."
            );
        }

        if (total == null) {
            warnings.add(
                    "Kunne ikke finne totalbeløp."
            );
        }

        if (items.isEmpty()) {
            warnings.add(
                    "Kunne ikke finne noen varelinjer."
            );
        }

        log.info(
                "PARSED RECEIPT DATE = {}",
                receiptDate
        );

        log.info(
                "PARSED MERCHANT = {}",
                merchant
        );

        log.info(
                "PARSED LOCATION = {}",
                location
        );

        log.info(
                "PARSED TOTAL = {}",
                total
        );

        log.info(
                "PARSED ITEMS = {}",
                items.size()
        );

        log.info(
                "OCR WARNINGS = {}",
                warnings
        );

        return new OcrResponse(
                merchant,
                location,
                receiptDate,
                total,
                items,
                rawText,
                warnings
        );
    }

    /*
     * ============================================================
     * NORMALIZATION
     * ============================================================
     */

    private String normalize(String rawText) {

        return rawText
                .replace('\u00A0', ' ')
                .replace('\u2013', '-')
                .replace('\u2014', '-')
                .replace('\u2212', '-')
                .replaceAll("[\\t]+", " ")
                .replaceAll(" +", " ")
                .trim();
    }

    /*
     * ============================================================
     * MERCHANT
     * ============================================================
     */

    private String parseMerchant(String text) {

        String upperText =
                text.toUpperCase(Locale.ROOT);

        for (String merchant : MERCHANTS) {

            if (upperText.contains(merchant)) {

                log.info(
                        "OCR MERCHANT FOUND: {}",
                        merchant
                );

                return merchant;
            }
        }

        log.warn("OCR MERCHANT NOT FOUND");

        return null;
    }

    /*
     * ============================================================
     * LOCATION
     * ============================================================
     *
     * The OCR may contain noise around the address.
     *
     * Example:
     *
     * ee HILLERENVEIEN s t s
     *
     * should become:
     *
     * HILLERENVEIEN
     *
     * We also support:
     *
     * HILLERENVEIEN 12
     * SMØLGANGEN: 49
     * KARL JOHANS GATE 15
     */

    private String parseLocation(String text) {

        String[] lines =
                text.split("\\R");

        /*
         * --------------------------------------------------------
         * 1. First look for street + house number.
         * --------------------------------------------------------
         */

        for (String rawLine : lines) {

            String line =
                    rawLine.trim();

            if (line.isBlank()) {
                continue;
            }

            if (isLocationExcluded(line)) {
                continue;
            }

            if (AMOUNT_PATTERN.matcher(line).find()) {
                continue;
            }

            String cleaned =
                    cleanLocation(line);

            Matcher addressMatcher =
                    ADDRESS_PATTERN.matcher(cleaned);

            if (addressMatcher.find()) {

                String street =
                        addressMatcher
                                .group(1)
                                .replaceAll(
                                        "\\s+",
                                        " "
                                )
                                .trim();

                String number =
                        addressMatcher
                                .group(2)
                                .trim();

                String location =
                        street + " " + number;

                if (isValidLocation(location)) {

                    log.info(
                            "OCR LOCATION FOUND: {}",
                            location
                    );

                    return location;
                }
            }
        }

        /*
         * --------------------------------------------------------
         * 2. Then look for a street name without house number.
         * --------------------------------------------------------
         *
         * This is what the current receipt needs:
         *
         * ee HILLERENVEIEN s t s
         *
         * The regex finds HILLERENVEIEN inside the noisy line.
         */

        for (String rawLine : lines) {

            String line =
                    rawLine.trim();

            if (line.isBlank()) {
                continue;
            }

            if (isLocationExcluded(line)) {
                continue;
            }

            /*
             * Product lines contain prices and therefore
             * cannot be locations.
             */
            if (AMOUNT_PATTERN.matcher(line).find()) {
                continue;
            }

            String cleaned =
                    cleanLocation(line);

            Matcher streetMatcher =
                    STREET_PATTERN.matcher(cleaned);

            if (streetMatcher.find()) {

                String location =
                        streetMatcher
                                .group(1)
                                .replaceAll(
                                        "\\s+",
                                        " "
                                )
                                .trim();

                if (isValidLocation(location)) {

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

    private boolean isLocationExcluded(String line) {

        String upper =
                line.toUpperCase(Locale.ROOT);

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
                || upper.contains("FORETAKSREGISTERET")
                || upper.contains("SALGSKVITTERING");
    }

    private String cleanLocation(String line) {

        return line
                .replaceAll(
                        "^[^A-Za-zÆØÅæøå]+",
                        ""
                )
                .replaceAll(
                        "[^A-Za-zÆØÅæøå0-9 .:'\\-]+",
                        " "
                )
                .replaceAll(
                        "\\s+",
                        " "
                )
                .trim();
    }

    private boolean isValidLocation(String location) {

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
                "(?i).*?(VEIEN|GATA|GATE)" +
                        "(\\s+\\d{1,4}[A-Za-z]?)?$"
        );
    }

    /*
     * ============================================================
     * DATE
     * ============================================================
     */

    private LocalDate parseReceiptDate(String text) {

        Matcher normalMatcher =
                NORMAL_DATE_PATTERN.matcher(text);

        if (normalMatcher.find()) {

            int day =
                    Integer.parseInt(
                            normalMatcher.group(1)
                    );

            int month =
                    Integer.parseInt(
                            normalMatcher.group(2)
                    );

            int year =
                    Integer.parseInt(
                            normalMatcher.group(3)
                    );

            if (year < 100) {
                year += 2000;
            }

            LocalDate normalDate =
                    createDate(
                            day,
                            month,
                            year
                    );

            if (normalDate != null) {

                log.info(
                        "OCR NORMAL DATE FOUND: {}",
                        normalDate
                );

                return normalDate;
            }
        }

        Matcher dateTimeMatcher =
                DATE_BEFORE_TIME_PATTERN.matcher(text);

        if (dateTimeMatcher.find()) {

            String candidate =
                    dateTimeMatcher.group(1);

            log.info(
                    "OCR DATE+TIME CANDIDATE: {}",
                    candidate
            );

            LocalDate recoveredDate =
                    parseCompactDate(candidate);

            if (recoveredDate != null) {

                log.info(
                        "OCR DATE RECOVERED: {} -> {}",
                        candidate,
                        recoveredDate
                );

                return recoveredDate;
            }
        }

        Matcher compactMatcher =
                COMPACT_DATE_PATTERN.matcher(text);

        while (compactMatcher.find()) {

            String candidate =
                    compactMatcher.group(1);

            LocalDate recoveredDate =
                    parseCompactDate(candidate);

            if (recoveredDate != null) {

                log.info(
                        "OCR COMPACT DATE RECOVERED: {} -> {}",
                        candidate,
                        recoveredDate
                );

                return recoveredDate;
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
                candidate.replaceAll(
                        "\\D",
                        ""
                );

        if (digits.length() == 6) {

            LocalDate directDate =
                    tryDdMmYy(digits);

            if (directDate != null) {
                return directDate;
            }
        }

        if (digits.length() == 8) {

            LocalDate directDate =
                    tryDdMmYyyy(digits);

            if (directDate != null) {
                return directDate;
            }

            String day =
                    digits.substring(0, 2);

            String year =
                    digits.substring(6, 8);

            String middle =
                    digits.substring(2, 6);

            for (int i = 0;
                 i < middle.length();
                 i++) {

                for (int j = i + 1;
                     j < middle.length();
                     j++) {

                    String month =
                            "" + middle.charAt(i)
                                    + middle.charAt(j);

                    String recovered =
                            day + month + year;

                    LocalDate recoveredDate =
                            tryDdMmYy(recovered);

                    if (recoveredDate != null) {
                        return recoveredDate;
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

                LocalDate recoveredDate =
                        tryDdMmYy(recovered);

                if (recoveredDate != null) {
                    return recoveredDate;
                }
            }
        }

        if (digits.length() > 8) {

            LocalDate recoveredDate =
                    findDdMmYySubsequence(digits);

            if (recoveredDate != null) {
                return recoveredDate;
            }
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
                    );

            year += 2000;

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

    /*
     * ============================================================
     * TOTAL
     * ============================================================
     */

    private BigDecimal parseTotal(String text) {

        Matcher sumMatcher =
                SUM_TOTAL_PATTERN.matcher(text);

        if (sumMatcher.find()) {

            BigDecimal total =
                    parseAmount(
                            sumMatcher.group(1)
                    );

            if (total != null) {

                log.info(
                        "OCR TOTAL FOUND FROM SUM: {}",
                        total
                );

                return total;
            }
        }

        Matcher bankMatcher =
                BANK_TOTAL_PATTERN.matcher(text);

        if (bankMatcher.find()) {

            BigDecimal total =
                    parseAmount(
                            bankMatcher.group(1)
                    );

            if (total != null) {

                log.info(
                        "OCR TOTAL FOUND FROM BANK: {}",
                        total
                );

                return total;
            }
        }

        String[] lines =
                text.split("\\R");

        for (String line : lines) {

            if (line
                    .toLowerCase(Locale.ROOT)
                    .contains("sum")) {

                Matcher matcher =
                        AMOUNT_PATTERN.matcher(line);

                BigDecimal lastAmount = null;

                while (matcher.find()) {

                    lastAmount =
                            parseAmount(
                                    matcher.group(1)
                            );
                }

                if (lastAmount != null) {

                    log.info(
                            "OCR TOTAL FOUND FROM SUM LINE: {}",
                            lastAmount
                    );

                    return lastAmount;
                }
            }
        }

        log.warn("OCR TOTAL NOT FOUND");

        return null;
    }

    private BigDecimal parseAmount(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {

            String normalized =
                    value
                            .trim()
                            .replace(" ", "");

            if (normalized.contains(",")
                    && normalized.contains(".")) {

                if (normalized.lastIndexOf(',')
                        > normalized.lastIndexOf('.')) {

                    normalized =
                            normalized
                                    .replace(".", "")
                                    .replace(",", ".");

                } else {

                    normalized =
                            normalized.replace(",", "");
                }

            } else if (normalized.contains(",")) {

                normalized =
                        normalized.replace(",", ".");

            } else if (normalized.contains(".")) {

                int decimalPosition =
                        normalized.lastIndexOf('.');

                int digitsAfterDecimal =
                        normalized.length()
                                - decimalPosition
                                - 1;

                if (digitsAfterDecimal != 2) {

                    normalized =
                            normalized.replace(
                                    ".",
                                    ""
                            );
                }
            }

            return new BigDecimal(normalized);

        } catch (NumberFormatException e) {

            log.warn(
                    "Could not parse amount: '{}'",
                    value
            );

            return null;
        }
    }

    /*
     * ============================================================
     * ITEMS
     * ============================================================
     */

    private List<ReceiptItem> parseItems(String text) {

        List<ReceiptItem> items =
                new ArrayList<>();

        String[] lines =
                text.split("\\R");

        for (String line : lines) {

            String cleaned =
                    line.trim();

            if (cleaned.isBlank()) {
                continue;
            }

            String upper =
                    cleaned.toUpperCase(Locale.ROOT);

            if (isMetadataLine(upper)) {

                log.debug(
                        "Ignoring receipt metadata line: {}",
                        cleaned
                );

                continue;
            }

            Matcher amountMatcher =
                    AMOUNT_PATTERN.matcher(cleaned);

            if (!amountMatcher.find()) {
                continue;
            }

            BigDecimal price =
                    parseAmount(
                            amountMatcher.group(1)
                    );

            if (price == null) {
                continue;
            }

            String itemName =
                    cleaned.substring(
                            0,
                            amountMatcher.start()
                    );

            itemName =
                    itemName
                            .replaceFirst(
                                    "^\\s*[-—–|]+\\s*",
                                    ""
                            )
                            .replaceFirst(
                                    "^\\s*[A-Za-z0-9ÆØÅæøå]{1,2}\\s*[-—–|]\\s*",
                                    ""
                            )
                            .replaceFirst(
                                    "^\\s*[A-Za-z0-9ÆØÅæøå]{1,2}\\s+",
                                    ""
                            )
                            .trim();

            /*
             * Remove VAT information at the end.
             *
             * OCR may read:
             *
             * 15%
             * 25%
             * 152
             */

            itemName =
                    itemName
                            .replaceFirst(
                                    "(?i)\\s*[-—–]?\\s*(?:15|25)\\s*%?\\s*$",
                                    ""
                            )
                            .replaceFirst(
                                    "(?i)\\s*[-—–]?\\s*(?:15|25)2\\s*$",
                                    ""
                            )
                            .trim();

            if (itemName.length() < 3) {
                continue;
            }

            if (!itemName.matches(
                    ".*[A-Za-zÆØÅæøå].*"
            )) {
                continue;
            }

            String itemUpper =
                    itemName.toUpperCase(Locale.ROOT);

            if (itemUpper.contains("KASSE")
                    || itemUpper.contains("SERIENR")
                    || itemUpper.contains("OPER")
                    || itemUpper.contains("KVITT")
                    || itemUpper.contains("ORG.NR")
                    || itemUpper.contains("BANK")
                    || itemUpper.contains("BETALING")
                    || itemUpper.contains("TRUMF")
                    || itemUpper.contains("MVA")
                    || itemUpper.contains("SUM")) {

                log.debug(
                        "Ignoring metadata-like item: {}",
                        itemName
                );

                continue;
            }

            itemName =
                    itemName
                            .replaceAll(
                                    "\\s+",
                                    " "
                            )
                            .trim();

            ReceiptItem item =
                    new ReceiptItem();

            item.setName(itemName);
            item.setQuantity(BigDecimal.ONE);
            item.setPrice(price);
            item.setCategory(
                    categorizeItem(itemName)
            );

            items.add(item);
        }

        log.info(
                "OCR ITEMS FOUND: {}",
                items.size()
        );

        return items;
    }

    private boolean isMetadataLine(String upper) {

        return upper.contains("SUM ")
                || upper.contains("BANK")
                || upper.contains("TRUMF")
                || upper.contains("BETALING")
                || upper.contains("MVA")
                || upper.contains("ORG.NR")
                || upper.contains("KASSE")
                || upper.contains("KVITT:")
                || upper.contains("SERIENR")
                || upper.contains("OPERNR")
                || upper.contains("FORETAKSREGISTERET")
                || upper.contains("SALGSKVITTERING");
    }

    /*
     * ============================================================
     * CATEGORY
     * ============================================================
     */

    private String categorizeItem(String itemName) {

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