package com.backend.budgetservice.budget;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class MerchantCategoryService {

    private final List<MerchantEntry> merchants = new ArrayList<>();

    public MerchantCategoryService() {
        loadMerchants();
    }

    private void loadMerchants() {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        new ClassPathResource("merchants.csv").getInputStream(),
                        StandardCharsets.UTF_8))) {

            String line = reader.readLine();

            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }

                String[] columns = line.split(",", -1);

                if (columns.length < 4) {
                    continue;
                }

                String name = columns[0].trim();
                String category = columns[1].trim();
                String subcategory = columns[2].trim();
                String aliases = columns[3].trim();

                if (name.isBlank() || category.isBlank()) {
                    continue;
                }

                List<String> searchNames = new ArrayList<>();
                searchNames.add(normalize(name));

                if (!aliases.isBlank()) {
                    for (String alias : aliases.split("\\|")) {
                        if (!alias.isBlank()) {
                            searchNames.add(normalize(alias));
                        }
                    }
                }

                merchants.add(new MerchantEntry(
                        category,
                        subcategory,
                        searchNames
                ));
            }

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Could not load merchants.csv from resources", e);
        }
    }

    public Optional<MerchantCategory> findCategory(String storeName) {
        if (storeName == null || storeName.isBlank()) {
            return Optional.empty();
        }

        String normalizedStore = normalize(storeName);

        MerchantEntry best = null;
        int bestLength = 0;

        for (MerchantEntry merchant : merchants) {
            for (String name : merchant.searchNames()) {
                if (name.length() > bestLength && matchesMerchant(normalizedStore, name)) {
                    best = merchant;
                    bestLength = name.length();
                }
            }
        }

        return Optional.ofNullable(best)
                .map(merchant -> new MerchantCategory(
                        merchant.category(),
                        merchant.subcategory()
                ));
    }

    private boolean matchesMerchant(String storeName, String merchantName) {
        return storeName.equals(merchantName)
                || storeName.startsWith(merchantName + " ");
    }

    private String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase()
                .replaceAll("[^A-Z0-9]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }

    private record MerchantEntry(
            String category,
            String subcategory,
            List<String> searchNames
    ) {}

    public record MerchantCategory(
            String category,
            String subcategory
    ) {}
}
