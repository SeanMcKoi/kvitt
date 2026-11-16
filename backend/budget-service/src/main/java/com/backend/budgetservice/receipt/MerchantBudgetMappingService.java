package com.backend.budgetservice.receipt;

import com.backend.budgetservice.budget.SubBudgetRepository;
import com.backend.budgetservice.budget.SubBudget;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MerchantBudgetMappingService {

    private final MerchantBudgetMappingRepository mappingRepository;
    private final SubBudgetRepository subBudgetRepository;

    public List<MerchantBudgetMapping> getMappings(Long userId) {
        if (userId == null) {
            return List.of();
        }

        return mappingRepository.findAll()
                .stream()
                .filter(mapping -> userId.equals(mapping.getUserId()))
                .toList();
    }

    public Optional<MerchantBudgetMapping> findMapping(
            Long userId,
            String storeName
    ) {
        if (userId == null || storeName == null || storeName.isBlank()) {
            return Optional.empty();
        }

        String normalizedStoreName = normalizeStoreName(storeName);


        Optional<MerchantBudgetMapping> exactMatch =
                mappingRepository.findByUserIdAndStoreName(
                        userId,
                        normalizedStoreName
                );

        if (exactMatch.isPresent()) {
            return exactMatch;
        }


        return mappingRepository.findAll()
                .stream()
                .filter(mapping -> userId.equals(mapping.getUserId()))
                .filter(mapping -> {
                    String mappedStoreName =
                            normalizeStoreName(mapping.getStoreName());

                    return normalizedStoreName.startsWith(
                            mappedStoreName + " "
                    );
                })
                .findFirst();
    }

    @Transactional
    public MerchantBudgetMapping saveMapping(
            Long userId,
            String storeName,
            Long subBudgetId
    ) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be empty");
        }

        if (storeName == null || storeName.isBlank()) {
            throw new IllegalArgumentException("Store name cannot be empty");
        }

        if (subBudgetId == null) {
            throw new IllegalArgumentException("Sub-budget ID cannot be empty");
        }

        SubBudget subBudget = subBudgetRepository
                .findByIdAndUserId(subBudgetId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Sub-budget does not exist for this user"
                        )
                );

        String normalizedStoreName = normalizeStoreName(storeName);

        MerchantBudgetMapping mapping = mappingRepository
                .findByUserIdAndStoreName(userId, normalizedStoreName)
                .orElseGet(MerchantBudgetMapping::new);

        mapping.setUserId(userId);
        mapping.setStoreName(normalizedStoreName);
        mapping.setSubBudgetId(subBudget.getId());

        return mappingRepository.save(mapping);
    }

    @Transactional
    public boolean deleteMapping(Long userId, String storeName) {
        Optional<MerchantBudgetMapping> mapping =
                findMapping(userId, storeName);

        if (mapping.isEmpty()) {
            return false;
        }

        mappingRepository.delete(mapping.get());
        return true;
    }

    private String normalizeStoreName(String storeName) {
        return storeName.trim()
                .replaceAll("\\s+", " ")
                .toUpperCase();
    }
}
