
package com.backend.budgetservice.budget;

import com.backend.budgetservice.receipt.MerchantBudgetMapping;
import com.backend.budgetservice.receipt.MerchantBudgetMappingService;
import com.backend.budgetservice.security.CurrentUserId;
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

    @GetMapping("/me")
    public ResponseEntity<BudgetResponse> getBudget(
            @CurrentUserId Long userId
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

    @GetMapping("/me/summary")
    public ResponseEntity<BudgetSummary> getBudgetSummary(
            @CurrentUserId Long userId
    ) {
        return budgetService.getBudgetSummary(userId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/me")
    public ResponseEntity<BudgetResponse> createOrUpdateBudget(
            @CurrentUserId Long userId,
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

    @GetMapping("/me/fixed-expenses")
    public ResponseEntity<List<FixedExpense>> getFixedExpenses(
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getFixedExpenses(userId)
        );
    }

    @PostMapping("/me/fixed-expenses")
    public ResponseEntity<FixedExpense> addFixedExpense(
            @CurrentUserId Long userId,
            @RequestBody FixedExpenseRequest request
    ) {
        FixedExpense fixedExpense = budgetService.addFixedExpense(
                userId,
                request.getAmount(),
                request.getCategory()
        );

        return ResponseEntity.ok(fixedExpense);
    }

    @DeleteMapping("/me/fixed-expenses/{expenseId}")
    public ResponseEntity<Void> deleteFixedExpense(
            @CurrentUserId Long userId,
            @PathVariable Long expenseId
    ) {
        budgetService.deleteFixedExpense(userId, expenseId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/history")
    public ResponseEntity<List<BudgetHistory>> getBudgetHistory(
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getBudgetHistory(userId)
        );
    }

    @GetMapping("/me/history/{year}/{month}")
    public ResponseEntity<BudgetHistory> getBudgetHistoryForMonth(
            @CurrentUserId Long userId,
            @PathVariable int year,
            @PathVariable int month
    ) {
        return budgetService.getBudgetHistoryForMonth(
                        userId,
                        year,
                        month
                )
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Sub-budgets

    @GetMapping("/me/sub-budgets")
    public ResponseEntity<List<SubBudget>> getSubBudgets(
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                subBudgetService.getSubBudgets(userId)
        );
    }

    @GetMapping("/me/sub-budget-usage")
    public ResponseEntity<Map<Long, BigDecimal>> getSubBudgetUsage(
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getSubBudgetSpendingThisMonth(userId)
        );
    }

    @PostMapping("/me/sub-budgets")
    public ResponseEntity<SubBudget> createSubBudget(
            @CurrentUserId Long userId,
            @RequestBody SubBudgetRequest request
    ) {
        SubBudget subBudget = subBudgetService.createSubBudget(
                userId,
                request.getName(),
                request.getAmount(),
                request.getColor()
        );

        return ResponseEntity.ok(subBudget);
    }

    @PutMapping("/me/sub-budgets/{subBudgetId}")
    public ResponseEntity<SubBudget> updateSubBudget(
            @CurrentUserId Long userId,
            @PathVariable Long subBudgetId,
            @RequestBody SubBudgetRequest request
    ) {
        return subBudgetService.updateSubBudget(
                        userId,
                        subBudgetId,
                        request.getName(),
                        request.getAmount(),
                        request.getColor()
                )
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/me/sub-budgets/{subBudgetId}")
    public ResponseEntity<Void> deleteSubBudget(
            @CurrentUserId Long userId,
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

    // Merchant mappings

    @GetMapping("/me/merchant-mappings")
    public ResponseEntity<List<MerchantBudgetMapping>> getMerchantMappings(
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                merchantBudgetMappingService.getMappings(userId)
        );
    }

    @PutMapping("/me/merchant-mappings")
    public ResponseEntity<MerchantBudgetMapping> saveMerchantMapping(
            @CurrentUserId Long userId,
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

    @DeleteMapping("/me/merchant-mappings")
    public ResponseEntity<Void> deleteMerchantMapping(
            @CurrentUserId Long userId,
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
        private String color;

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

        public String getColor() {
            return color;
        }

        public void setColor(String color) {
            this.color = color;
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
