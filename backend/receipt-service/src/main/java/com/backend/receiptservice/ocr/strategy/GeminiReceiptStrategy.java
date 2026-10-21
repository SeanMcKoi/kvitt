package com.backend.receiptservice.ocr.strategy;

import com.backend.receiptservice.ocr.ItemCategorizer;
import com.backend.receiptservice.ocr.model.AiReceiptResult;
import com.backend.receiptservice.ocr.model.OcrResponse;
import com.backend.receiptservice.receipt.ReceiptItem;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.genai.Client;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class GeminiReceiptStrategy {

    private static final Logger log = LoggerFactory.getLogger(GeminiReceiptStrategy.class);

    private final String apiKey;
    private final String modelName;
    private final ObjectMapper objectMapper;
    private final ItemCategorizer categorizer;

    public GeminiReceiptStrategy(
            @Value("${gemini.api.key}") String apiKey,
            @Value("${gemini.model:models/gemini-3.8-flash}") String modelName,
            ItemCategorizer categorizer) {
        this.apiKey = apiKey;
        this.modelName = modelName;
        this.categorizer = categorizer;
        this.objectMapper = new ObjectMapper();
    }

    public OcrResponse parseImage(byte[] imageBytes, String mimeType) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY environment variable is missing.");
        }

        Client client = Client.builder().apiKey(apiKey).build();

        String prompt = """
                Analyze this store receipt image and return JSON strictly matching this schema:
                {
                  "merchant": "Store Name",
                  "location": "Location or Address",
                  "receiptDate": "YYYY-MM-DD",
                  "total": 0.00,
                  "items": [
                    {
                      "name": "Item Description",
                      "quantity": 1,
                      "price": 0.00
                    }
                  ]
                }
                
                Rules:
                1. Clean item names: remove tax flags (e.g., '15%', '25%') and leading/trailing OCR artifacts (like ';', ':', '|').
                2. If bottle deposit ('Pant' or '+ Pant') appears, keep it as its own separate item named '+ Pant'.
                3. Ensure receiptDate is in strict ISO format YYYY-MM-DD.
                4. "price" is the price of ONE unit and "quantity" is how many units were bought, so price x quantity is the line total.
                   When the same item is bought several times, the receipt shows the line total on the item line and a line like
                   "3 X 24,90" below it: return quantity 3 and price 24.90, not quantity 1 and price 74.70.
                5. A multipack (e.g. '6PK', '6X0,5L', '12STK', '4X125G') bought once is ONE unit: quantity 1 and price = the pack price.
                   Never turn the pack size into the quantity, and keep the pack size in the item name so a 6-pack and a single
                   can of the same drink stay different items.
                6. Weighed goods (lines like '0,846 kg x kr 27,90'): quantity 1 and price = the line total.
                """;

        String actualMimeType = (mimeType != null && mimeType.contains("png")) ? "image/png" : "image/jpeg";

        Content content = Content.fromParts(
                Part.fromText(prompt),
                Part.fromBytes(imageBytes, actualMimeType)
        );

        GenerateContentConfig config = GenerateContentConfig.builder()
                .responseMimeType("application/json")
                .temperature(0.0f)
                .build();

        GenerateContentResponse response = client.models.generateContent(modelName, content, config);
        String jsonText = response.text();

        log.info("Gemini Raw Vision Output: {}", jsonText);

        try {
            AiReceiptResult aiResult = objectMapper.readValue(jsonText, AiReceiptResult.class);
            return mapToOcrResponse(aiResult, jsonText);
        } catch (Exception e) {
            log.error("Failed to parse Gemini JSON output: {}", e.getMessage(), e);
            throw new RuntimeException("Gemini output parsing error", e);
        }
    }

    private OcrResponse mapToOcrResponse(AiReceiptResult result, String rawText) {
        List<ReceiptItem> items = new ArrayList<>();

        if (result != null && result.items() != null) {
            for (AiReceiptResult.AiItem aiItem : result.items()) {
                ReceiptItem item = new ReceiptItem();
                item.setName(aiItem.name());
                item.setPrice(aiItem.price());
                item.setQuantity(aiItem.quantity() != null ? aiItem.quantity() : BigDecimal.ONE);
                item.setCategory(categorizer.categorize(aiItem.name()));
                items.add(item);
            }
        }

        LocalDate date = null;
        if (result != null && result.receiptDate() != null) {
            try {
                date = LocalDate.parse(result.receiptDate());
            } catch (Exception ignored) {}
        }

        List<String> warnings = new ArrayList<>();
        if (date == null) warnings.add("Kunne ikke verifisere dato.");
        if (result == null || result.total() == null) warnings.add("Kunne ikke verifisere totalbeløp.");
        if (items.isEmpty()) warnings.add("Kunne ikke finne noen varelinjer.");

        return new OcrResponse(
                result != null ? result.merchant() : "Unknown",
                result != null ? result.location() : null,
                date,
                result != null ? result.total() : null,
                items,
                rawText,
                warnings
        );
    }
}