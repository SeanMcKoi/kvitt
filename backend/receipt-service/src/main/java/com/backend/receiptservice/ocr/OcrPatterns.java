package com.backend.receiptservice.ocr;

import java.util.regex.Pattern;

public final class OcrPatterns {

    private OcrPatterns() {
    }

    // Date
    public static final Pattern NORMAL_DATE =
            Pattern.compile(
                    "\\b(\\d{1,2})\\s*[.\\-/]\\s*(\\d{1,2})\\s*[.\\-/]\\s*(\\d{2}|\\d{4})\\b"
            );

    public static final Pattern DATE_BEFORE_TIME =
            Pattern.compile(
                    "\\b([0-9]{6,10})\\s+(?:[0-9]{1,2}:[0-9]{2})"
            );

    public static final Pattern COMPACT_DATE =
            Pattern.compile("\\b(\\d{6,10})\\b");

    // Amounts
    public static final Pattern SUM_TOTAL =
            Pattern.compile(
                    "(?i)sum\\s+\\d+\\s+varer\\s+" +
                            "([0-9]{1,5}(?:[ .]\\d{3})*\\s*[,.]\\s*\\d{2})(?!\\d)"
            );

    public static final Pattern BANK_TOTAL =
            Pattern.compile(
                    "(?i)bank\\s*[^0-9]{0,10}" +
                            "([0-9]{1,5}(?:[ .]\\d{3})*\\s*[,.]\\s*\\d{2})(?!\\d)"
            );

    public static final Pattern AMOUNT =
            Pattern.compile(
                    "(?<!\\d)" +
                            "(\\d{1,5}(?:[ .]\\d{3})*\\s*[,.]\\s*\\d{2})" +
                            "(?!\\d)"
            );

    // Weighted products
    public static final Pattern WEIGHT_DETAIL =
            Pattern.compile(
                    "(?i)^\\s*" +
                            "(\\d+[,.]\\d+)\\s*(?:kg|k9|ka)\\s*" +
                            "x\\s*kr\\s*" +
                            "([0-9]{1,5}(?:[ .]\\d{3})*\\s*[,.]\\s*\\d{2})"
            );

    // Location
    public static final Pattern ADDRESS =
            Pattern.compile(
                    "(?i)\\b(" +
                            "[A-Za-zÆØÅæøå][A-Za-zÆØÅæøå'-]*" +
                            "(?:\\s+[A-Za-zÆØÅæøå][A-Za-zÆØÅæøå'-]*)*" +
                            "\\s+(?:VEIEN|GATA|GATE|GANGEN)" +
                            "|" +
                            "[A-Za-zÆØÅæøå][A-Za-zÆØÅæøå'-]*" +
                            "(?:VEIEN|GATA|GATE|GANGEN)" +
                            ")" +
                            "\\s*[:,-]?\\s*" +
                            "(\\d{1,4}[A-Za-z]?)\\b"
            );

    public static final Pattern STREET =
            Pattern.compile(
                    "(?i)\\b(" +
                            "[A-Za-zÆØÅæøå][A-Za-zÆØÅæøå'-]*" +
                            "(?:\\s+[A-Za-zÆØÅæøå][A-Za-zÆØÅæøå'-]*)*" +
                            "\\s+(?:VEIEN|GATA|GATE|GANGEN)" +
                            "|" +
                            "[A-Za-zÆØÅæøå][A-Za-zÆØÅæøå'-]*" +
                            "(?:VEIEN|GATA|GATE|GANGEN)" +
                            ")\\b"
            );
}