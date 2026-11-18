package com.backend.receiptservice.ocr.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LocationParser {

    private static final Logger log = LoggerFactory.getLogger(LocationParser.class);

    private static final Pattern ADDRESS_PATTERN = Pattern.compile(
            "(?i)(?<!\\p{L})((?:\\p{L}+[ \\t]+){0,3}\\p{L}*(?:VEIEN|VEI|GATEN|GATA|GATE|TORGET|TORG|PLASSEN|PLASS)[ \\t]*\\d{1,4}[A-Za-z]?)(?![\\p{L}\\d])"
    );

    public String parse(String text) {
        if (text == null || text.isBlank()) return null;

        Matcher matcher = ADDRESS_PATTERN.matcher(text);
        if (matcher.find()) {
            String location = matcher.group(1).replaceAll("\\s+", " ").trim();
            log.info("OCR LOCATION FOUND: {}", location);
            return location;
        }

        log.warn("OCR LOCATION NOT FOUND");
        return null;
    }
}