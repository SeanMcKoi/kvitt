package com.backend.receiptservice.ocr;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class ItemCategorizer {

    private static final Set<String> DEPOSIT_WORDS = Set.of("PANT", "FLASKEPANT", "BURPANT");

    private static final Pattern DISH_SEPARATOR = Pattern.compile("(?i)\\s+(?:I|MED)\\s+");

    /** Returns the category identifier (an {@link ItemCategory} name) for the given item name. */
    public String categorize(String itemName) {
        return classify(itemName).name();
    }

    public ItemCategory classify(String itemName) {
        List<String> tokens = ItemNameNormalizer.tokenize(itemName);
        if (tokens.isEmpty()) {
            return ItemCategory.OTHER;
        }

        // A line that is only a deposit word. "Coca-Cola 0,5L Pant" is still a drink.
        if (tokens.size() == 1 && DEPOSIT_WORDS.contains(tokens.get(0))) {
            return ItemCategory.DEPOSIT;
        }

        String[] parts = DISH_SEPARATOR.split(itemName.trim(), 2);
        if (parts.length == 2) {
            ItemCategory main = classifyTokens(ItemNameNormalizer.tokenize(parts[0]));
            if (main != ItemCategory.OTHER) {
                return main;
            }
        }

        return classifyTokens(tokens);
    }

    private static ItemCategory classifyTokens(List<String> tokens) {
        for (CategoryRules.Rule rule : CategoryRules.ORDERED) {
            if (rule.matchesHead(tokens)) {
                return rule.category();
            }
        }
        for (CategoryRules.Rule rule : CategoryRules.ORDERED) {
            if (rule.matchesWord(tokens)) {
                return rule.category();
            }
        }
        return ItemCategory.OTHER;
    }
}