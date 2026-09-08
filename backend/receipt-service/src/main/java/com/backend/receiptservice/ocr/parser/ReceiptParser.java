package com.backend.receiptservice.ocr.parser;

import com.backend.receiptservice.ocr.ItemCategorizer;
import com.backend.receiptservice.ocr.model.OcrResponse;
import com.backend.receiptservice.ocr.ReceiptParsingException;
import com.backend.receiptservice.receipt.ReceiptItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReceiptParser {

    private static final Logger log =
            LoggerFactory.getLogger(ReceiptParser.class);

    private final MerchantParser merchantParser;
    private final DateParser dateParser;
    private final LocationParser locationParser;
    private final TotalParser totalParser;
    private final ItemParser itemParser;

    public ReceiptParser() {

        this.merchantParser =
                new MerchantParser();

        this.dateParser =
                new DateParser();

        this.locationParser =
                new LocationParser();

        this.totalParser =
                new TotalParser();

        this.itemParser =
                new ItemParser(
                        new ItemCategorizer()
                );
    }

    public OcrResponse parse(String rawText) {

        log.info(
                "========== START RECEIPT PARSING =========="
        );

        if (rawText == null || rawText.isBlank()) {
            throw new ReceiptParsingException(
                    "OCR returnerte ingen tekst."
            );
        }

        String text = normalize(rawText);

        String merchant =
                merchantParser.parse(text);

        String location =
                locationParser.parse(text);

        LocalDate date =
                dateParser.parse(text);

        BigDecimal total =
                totalParser.parse(text);

        List<ReceiptItem> items =
                itemParser.parse(text);

        List<String> warnings =
                createWarnings(
                        merchant,
                        location,
                        date,
                        total,
                        items
                );

        log.info(
                "PARSED RECEIPT: date={}, merchant={}, location={}, total={}, items={}, warnings={}",
                date,
                merchant,
                location,
                total,
                items.size(),
                warnings
        );

        return new OcrResponse(
                merchant,
                location,
                date,
                total,
                items,
                rawText,
                warnings
        );
    }

    private List<String> createWarnings(
            String merchant,
            String location,
            LocalDate date,
            BigDecimal total,
            List<ReceiptItem> items
    ) {

        List<String> warnings =
                new ArrayList<>();

        addWarning(
                warnings,
                merchant == null,
                "Kunne ikke finne butikk."
        );

        addWarning(
                warnings,
                location == null,
                "Kunne ikke finne lokasjon."
        );

        addWarning(
                warnings,
                date == null,
                "Kunne ikke finne dato."
        );

        addWarning(
                warnings,
                total == null,
                "Kunne ikke finne totalbeløp."
        );

        addWarning(
                warnings,
                items.isEmpty(),
                "Kunne ikke finne noen varelinjer."
        );

        return warnings;
    }

    private void addWarning(
            List<String> warnings,
            boolean condition,
            String message
    ) {
        if (condition) {
            warnings.add(message);
        }
    }

    private String normalize(String text) {

        return text
                .replace('\u00A0', ' ')
                .replace('\u2013', '-')
                .replace('\u2014', '-')
                .replace('\u2212', '-')
                .replaceAll("[\\t]+", " ")
                .replaceAll(" +", " ")
                .trim();
    }
}