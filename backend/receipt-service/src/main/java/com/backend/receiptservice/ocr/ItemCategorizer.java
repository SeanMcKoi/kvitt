package com.backend.receiptservice.ocr;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class ItemCategorizer {

    private static final Set<String> DEPOSIT_WORDS = Set.of("PANT", "FLASKEPANT", "BURPANT");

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