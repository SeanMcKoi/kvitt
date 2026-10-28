package com.backend.budgetservice.budget;

import com.backend.budgetservice.receipt.MerchantBudgetMapping;
import com.backend.budgetservice.receipt.MerchantBudgetMappingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/budget")
public class BudgetController {

    private final BudgetService budgetService;
    private final SubBudgetService subBudgetService;
    private final MerchantBudgetMappingService merchantBudgetMappingService;

    public BudgetController(
            BudgetService budgetService,
            SubBudgetService subBudgetService,
            MerchantBudgetMappingService merchantBudgetMappingService
    ) {
        this.budgetService = budgetService;
        this.subBudgetService = subBudgetService;
        this.merchantBudgetMappingService = merchantBudgetMappingService;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<BudgetResponse> getBudget(
            @PathVariable Long userId
    ) {
        return budgetService.getBudget(userId)
                .map(budget -> ResponseEntity.ok(
                        new BudgetResponse(
                                budget.getId(),
                                budget.getUserId(),
                                budget.getAmount()
                        )
                ))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{userId}/summary")
    public ResponseEntity<BudgetSummary> getBudgetSummary(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getBudgetSummary(userId)
        );
    }

    @PostMapping("/{userId}")
    public ResponseEntity<BudgetResponse> createOrUpdateBudget(
            @PathVariable Long userId,
            @RequestBody BudgetRequest request
    ) {
        Budget budget = budgetService.createOrUpdateBudget(
                userId,
                request.getAmount()
        );

        return ResponseEntity.ok(
                new BudgetResponse(
                        budget.getId(),
                        budget.getUserId(),
                        budget.getAmount()
                )
        );
    }

    @GetMapping("/{userId}/fixed-expenses")
    public ResponseEntity<List<FixedExpense>> getFixedExpenses(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getFixedExpenses(userId)
        );
    }

    @PostMapping("/{userId}/fixed-expenses")
    public ResponseEntity<FixedExpense> addFixedExpense(
            @PathVariable Long userId,
            @RequestBody FixedExpenseRequest request
    ) {
        FixedExpense fixedExpense = budgetService.addFixedExpense(
                userId,
                request.getAmount(),
                request.getCategory()
        );

        return ResponseEntity.ok(fixedExpense);
    }

    @DeleteMapping("/{userId}/fixed-expenses/{expenseId}")
    public ResponseEntity<Void> deleteFixedExpense(
            @PathVariable Long userId,
            @PathVariable Long expenseId
    ) {
        budgetService.deleteFixedExpense(userId, expenseId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{userId}/history")
    public ResponseEntity<List<BudgetHistory>> getBudgetHistory(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getBudgetHistory(userId)
        );
    }

    @GetMapping("/{userId}/history/{year}/{month}")
    public ResponseEntity<BudgetHistory> getBudgetHistoryForMonth(
            @PathVariable Long userId,
            @PathVariable int year,
            @PathVariable int month
    ) {
        return budgetService.getBudgetHistoryForMonth(userId, year, month)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{userId}/sub-budgets")
    public ResponseEntity<List<SubBudget>> getSubBudgets(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                subBudgetService.getSubBudgets(userId)
        );
    }

    @GetMapping("/{userId}/sub-budget-usage")
    public ResponseEntity<Map<Long, BigDecimal>> getSubBudgetUsage(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getSubBudgetSpendingThisMonth(userId)
        );
    }

    @PostMapping("/{userId}/sub-budgets")
    public ResponseEntity<SubBudget> createSubBudget(
            @PathVariable Long userId,
            @RequestBody SubBudgetRequest request
    ) {
        SubBudget subBudget = subBudgetService.createSubBudget(
                userId,
                request.getName(),
                request.getAmount()
        );

        return ResponseEntity.ok(subBudget);
    }

    @PutMapping("/{userId}/sub-budgets/{subBudgetId}")
    public ResponseEntity<SubBudget> updateSubBudget(
            @PathVariable Long userId,
            @PathVariable Long subBudgetId,
            @RequestBody SubBudgetRequest request
    ) {
        return subBudgetService.updateSubBudget(
                        userId,
                        subBudgetId,
                        request.getName(),
                        request.getAmount()
                )
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{userId}/sub-budgets/{subBudgetId}")
    public ResponseEntity<Void> deleteSubBudget(
            @PathVariable Long userId,
            @PathVariable Long subBudgetId
    ) {
        boolean deleted = subBudgetService.deleteSubBudget(
                userId,
                subBudgetId
        );

        if (!deleted) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{userId}/merchant-mappings")
    public ResponseEntity<List<MerchantBudgetMapping>> getMerchantMappings(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                merchantBudgetMappingService.getMappings(userId)
        );
    }

    @PutMapping("/{userId}/merchant-mappings")
    public ResponseEntity<MerchantBudgetMapping> saveMerchantMapping(
            @PathVariable Long userId,
            @RequestBody MerchantMappingRequest request
    ) {
        MerchantBudgetMapping mapping =
                merchantBudgetMappingService.saveMapping(
                        userId,
                        request.getStoreName(),
                        request.getSubBudgetId()
                );

        return ResponseEntity.ok(mapping);
    }

    @DeleteMapping("/{userId}/merchant-mappings")
    public ResponseEntity<Void> deleteMerchantMapping(
            @PathVariable Long userId,
            @RequestParam String storeName
    ) {
        boolean deleted = merchantBudgetMappingService.deleteMapping(
                userId,
                storeName
        );

        if (!deleted) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    public static class BudgetRequest {
        private BigDecimal amount;

        public BudgetRequest() {
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }
    }

    public static class FixedExpenseRequest {
        private BigDecimal amount;
        private String category;

        public FixedExpenseRequest() {
        }

        public String getCategory() {
            return category;
        }

        public void setCategory(String category) {
            this.category = category;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }
    }

    public static class SubBudgetRequest {
        private String name;
        private BigDecimal amount;

        public SubBudgetRequest() {
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }
    }

    public static class MerchantMappingRequest {
        private String storeName;
        private Long subBudgetId;

        public MerchantMappingRequest() {
        }

        public String getStoreName() {
            return storeName;
        }

        public void setStoreName(String storeName) {
            this.storeName = storeName;
        }

        public Long getSubBudgetId() {
            return subBudgetId;
        }

        public void setSubBudgetId(Long subBudgetId) {
            this.subBudgetId = subBudgetId;
        }
    }
}
