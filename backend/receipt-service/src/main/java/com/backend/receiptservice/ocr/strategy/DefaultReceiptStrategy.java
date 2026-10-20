package com.backend.receiptservice.ocr.strategy;

import com.backend.receiptservice.ocr.model.OcrResponse;
import com.backend.receiptservice.ocr.parser.DateParser;
import com.backend.receiptservice.ocr.parser.ItemParser;
import com.backend.receiptservice.ocr.parser.LocationParser;
import com.backend.receiptservice.ocr.parser.TotalParser;
import com.backend.receiptservice.ocr.ItemCategorizer;
import com.backend.receiptservice.receipt.ReceiptItem;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class DefaultReceiptStrategy implements ReceiptParsingStrategy {

    private final DateParser dateParser = new DateParser();
    private final LocationParser locationParser = new LocationParser();
    private final TotalParser totalParser = new TotalParser();
    private final ItemParser itemParser;

    public DefaultReceiptStrategy(ItemCategorizer categorizer) {
        this.itemParser = new ItemParser(categorizer);
    }

    @Override
    public boolean supports(String merchant) {
        return true; // Catch-all default
    }

    @Override
    public OcrResponse parse(String rawText, String merchant) {
        String location = locationParser.parse(rawText);
        LocalDate date = dateParser.parse(rawText);
        BigDecimal total = totalParser.parse(rawText);
        List<ReceiptItem> items = itemParser.parse(rawText);

        List<String> warnings = new ArrayList<>();
        if (merchant == null) warnings.add("Kunne ikke finne butikk.");
        if (location == null) warnings.add("Kunne ikke finne lokasjon.");
        if (date == null) warnings.add("Kunne ikke finne dato.");
        if (total == null) warnings.add("Kunne ikke finne totalbeløp.");
        if (items.isEmpty()) warnings.add("Kunne ikke finne noen varelinjer.");

        return new OcrResponse(merchant, location, date, total, items, rawText, warnings);
    }
}