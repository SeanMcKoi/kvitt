package com.backend.analyticsservice.analysis;

import com.backend.analyticsservice.analysis.dto.CategorySpendDto;
import com.backend.analyticsservice.analysis.dto.DailySpendDto;
import com.backend.analyticsservice.analysis.dto.MonthlyCategorySpendDto;
import com.backend.analyticsservice.analysis.dto.MonthlySpendDto;
import com.backend.analyticsservice.analysis.dto.PricePointDto;
import com.backend.analyticsservice.analysis.dto.ReceiptTotalDto;
import com.backend.analyticsservice.analysis.dto.SpendingSummaryDto;
import com.backend.analyticsservice.analysis.dto.StoreSpendDto;
import com.backend.analyticsservice.analysis.dto.TopItemDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class AnalyticsQueryRepository {

    static final String UNCATEGORIZED = "Uncategorized";

    private static final String DTO = "com.backend.analyticsservice.analysis.dto.";
    private static final String RECEIPTS = "from ReceiptSnapshot r";
    private static final String ITEMS = "from ReceiptSnapshotItem i join i.receipt r";
    private static final String ITEM_AMOUNT = "sum(i.price * i.quantity)";
    private static final String CATEGORY = "coalesce(i.category, '" + UNCATEGORIZED + "')";
    private static final String ITEM_KEY = "lower(trim(i.name))";
    private static final String MONTH = "cast(function('to_char', r.receiptDate, 'YYYY-MM') as string)";

    private final EntityManager entityManager;

    public SpendingSummaryDto sumSpendingSummary(Long userId, AnalyticsFilter filter) {

        Predicates where = Predicates.of(userId, filter);

        if (filter.hasCategory()) {
            return query(SpendingSummaryDto.class, """
                    select new %sSpendingSummaryDto(count(distinct r), %s, count(i))
                    %s %s
                    """.formatted(DTO, ITEM_AMOUNT, ITEMS, where.clause()), where)
                    .getSingleResult();
        }

        Object[] receipts = query(Object[].class, """
                select count(r), sum(r.totalAmount)
                %s %s
                """.formatted(RECEIPTS, where.clause()), where)
                .getSingleResult();

        Long itemCount = query(Long.class, """
                select count(i)
                %s %s
                """.formatted(ITEMS, where.clause()), where)
                .getSingleResult();

        return new SpendingSummaryDto(
                (Long) receipts[0],
                (BigDecimal) receipts[1],
                itemCount
        );
    }

    public List<CategorySpendDto> sumSpendingByCategory(Long userId, AnalyticsFilter filter) {

        Predicates where = Predicates.of(userId, filter);

        return query(CategorySpendDto.class, """
                select new %sCategorySpendDto(%s, %s, count(i))
                %s %s
                group by i.category
                order by %s desc
                """.formatted(DTO, CATEGORY, ITEM_AMOUNT, ITEMS, where.clause(), ITEM_AMOUNT), where)
                .getResultList();
    }

    public List<StoreSpendDto> sumSpendingByStore(Long userId, AnalyticsFilter filter) {

        Predicates where = Predicates.of(userId, filter);
        Measure measure = Measure.of(filter);

        return query(StoreSpendDto.class, """
                select new %sStoreSpendDto(r.storeName, %s, %s, max(r.receiptDate))
                %s %s
                group by r.storeName
                order by %s desc
                """.formatted(
                DTO, measure.amount(), measure.receiptCount(),
                measure.source(), where.clause(),
                measure.amount()
        ), where)
                .getResultList();
    }

    public List<MonthlySpendDto> sumSpendingByMonth(Long userId, AnalyticsFilter filter) {

        Predicates where = Predicates.of(userId, filter).and("r.receiptDate is not null");
        Measure measure = Measure.of(filter);

        return query(MonthlySpendDto.class, """
                select new %sMonthlySpendDto(%s, %s)
                %s %s
                group by %s
                order by %s
                """.formatted(
                DTO, MONTH, measure.amount(),
                measure.source(), where.clause(),
                MONTH, MONTH
        ), where)
                .getResultList();
    }

    public List<MonthlyCategorySpendDto> sumSpendingByMonthAndCategory(Long userId, AnalyticsFilter filter) {

        Predicates where = Predicates.of(userId, filter).and("r.receiptDate is not null");

        return query(MonthlyCategorySpendDto.class, """
                select new %sMonthlyCategorySpendDto(%s, %s, %s)
                %s %s
                group by %s, i.category
                order by %s
                """.formatted(
                DTO, MONTH, CATEGORY, ITEM_AMOUNT,
                ITEMS, where.clause(),
                MONTH, MONTH
        ), where)
                .getResultList();
    }

    public List<DailySpendDto> sumSpendingByDay(Long userId, AnalyticsFilter filter) {

        Predicates where = Predicates.of(userId, filter).and("r.receiptDate is not null");
        Measure measure = Measure.of(filter);

        return query(DailySpendDto.class, """
                select new %sDailySpendDto(r.receiptDate, %s, %s)
                %s %s
                group by r.receiptDate
                order by r.receiptDate
                """.formatted(
                DTO, measure.amount(), measure.receiptCount(),
                measure.source(), where.clause()
        ), where)
                .getResultList();
    }

    public List<TopItemDto> findTopItems(Long userId, AnalyticsFilter filter, ItemSort sort, int limit) {

        Predicates where = Predicates.of(userId, filter);

        String order = sort == ItemSort.SPEND
                ? ITEM_AMOUNT + " desc"
                : "count(distinct r) desc, " + ITEM_AMOUNT + " desc";

        List<Object[]> totals = query(Object[].class, """
                select %s, %s, count(distinct r), sum(i.quantity)
                %s %s
                group by %s
                order by %s
                """.formatted(
                ITEM_KEY, ITEM_AMOUNT,
                ITEMS, where.clause(),
                ITEM_KEY,
                order
        ), where)
                .setMaxResults(limit)
                .getResultList();

        if (totals.isEmpty()) {
            return List.of();
        }

        Map<String, Object[]> latestByKey = findLatestPurchases(
                where,
                totals.stream().map(row -> (String) row[0]).toList()
        );

        return totals.stream()
                .map(row -> {
                    BigDecimal totalSpent = (BigDecimal) row[1];
                    BigDecimal totalQuantity = (BigDecimal) row[3];
                    Object[] latest = latestByKey.get((String) row[0]);

                    return new TopItemDto(
                            (String) latest[1],
                            totalSpent,
                            (Long) row[2],
                            totalQuantity,
                            averageUnitPrice(totalSpent, totalQuantity),
                            (BigDecimal) latest[2],
                            (LocalDate) latest[3]
                    );
                })
                .toList();
    }

    public List<PricePointDto> findPriceHistory(Long userId, String itemName) {

        Predicates where = Predicates.of(userId, AnalyticsFilter.none())
                .and("r.receiptDate is not null")
                .and(ITEM_KEY + " = lower(trim(:itemName))", "itemName", itemName);

        return query(PricePointDto.class, """
                select new %sPricePointDto(r.receiptDate, r.storeName, i.price)
                %s %s
                order by r.receiptDate, r.id
                """.formatted(DTO, ITEMS, where.clause()), where)
                .getResultList();
    }

    public Optional<ReceiptTotalDto> findLargestReceipt(Long userId, AnalyticsFilter filter) {

        Predicates where = Predicates.of(userId, filter);

        return query(ReceiptTotalDto.class, """
                select new %sReceiptTotalDto(r.storeName, r.receiptDate, r.totalAmount)
                %s %s
                order by r.totalAmount desc, r.receiptDate desc
                """.formatted(DTO, RECEIPTS, where.clause()), where)
                .setMaxResults(1)
                .getResultStream()
                .findFirst();
    }

    public Optional<LocalDate> findFirstReceiptDate(Long userId) {

        Predicates where = Predicates.of(userId, AnalyticsFilter.none());

        return Optional.ofNullable(
                query(LocalDate.class, """
                        select min(r.receiptDate)
                        %s %s
                        """.formatted(RECEIPTS, where.clause()), where)
                        .getSingleResult()
        );
    }

    private Map<String, Object[]> findLatestPurchases(Predicates where, List<String> keys) {

        Predicates latestWhere = where.and(ITEM_KEY + " in :itemKeys", "itemKeys", keys);

        List<Object[]> rows = query(Object[].class, """
                select %s, i.name, i.price, r.receiptDate
                %s %s
                order by r.receiptDate desc nulls last, r.id desc
                """.formatted(ITEM_KEY, ITEMS, latestWhere.clause()), latestWhere)
                .getResultList();

        Map<String, Object[]> latestByKey = new HashMap<>();

        for (Object[] row : rows) {
            latestByKey.putIfAbsent((String) row[0], row);
        }

        return latestByKey;
    }

    static BigDecimal averageUnitPrice(BigDecimal totalSpent, BigDecimal totalQuantity) {

        if (totalSpent == null || totalQuantity == null || totalQuantity.signum() == 0) {
            return null;
        }

        return totalSpent.divide(totalQuantity, 2, RoundingMode.HALF_UP);
    }

    private <T> TypedQuery<T> query(Class<T> type, String jpql, Predicates where) {

        TypedQuery<T> query = entityManager.createQuery(jpql, type);

        where.params().forEach(query::setParameter);

        return query;
    }

    private record Measure(String source, String amount, String receiptCount) {

        static Measure of(AnalyticsFilter filter) {
            return filter.hasCategory()
                    ? new Measure(ITEMS, ITEM_AMOUNT, "count(distinct r)")
                    : new Measure(RECEIPTS, "sum(r.totalAmount)", "count(r)");
        }
    }

    record Predicates(String clause, Map<String, Object> params) {

        static Predicates of(Long userId, AnalyticsFilter filter) {

            List<String> conditions = new ArrayList<>();
            Map<String, Object> params = new LinkedHashMap<>();

            conditions.add("r.userId = :userId");
            params.put("userId", userId);

            if (filter.from() != null) {
                conditions.add("r.receiptDate >= :from");
                params.put("from", filter.from());
            }

            if (filter.to() != null) {
                conditions.add("r.receiptDate <= :to");
                params.put("to", filter.to());
            }

            if (filter.store() != null) {
                conditions.add("r.storeName = :store");
                params.put("store", filter.store());
            }

            if (filter.category() != null) {
                conditions.add(CATEGORY + " = :category");
                params.put("category", filter.category());
            }

            return new Predicates("where " + String.join(" and ", conditions), params);
        }

        Predicates and(String condition) {
            return new Predicates(clause + " and " + condition, params);
        }

        Predicates and(String condition, String param, Object value) {

            Map<String, Object> nextParams = new LinkedHashMap<>(params);
            nextParams.put(param, value);

            return new Predicates(clause + " and " + condition, nextParams);
        }
    }
}
