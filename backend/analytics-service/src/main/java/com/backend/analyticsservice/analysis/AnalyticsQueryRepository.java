package com.backend.analyticsservice.analysis;

import com.backend.analyticsservice.analysis.dto.CategorySpendDto;
import com.backend.analyticsservice.analysis.dto.DailySpendDto;
import com.backend.analyticsservice.analysis.dto.MonthlyCategorySpendDto;
import com.backend.analyticsservice.analysis.dto.MonthlySpendDto;
import com.backend.analyticsservice.analysis.dto.SpendingSummaryDto;
import com.backend.analyticsservice.analysis.dto.StoreSpendDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class AnalyticsQueryRepository {

    static final String UNCATEGORIZED = "Uncategorized";

    private static final String DTO = "com.backend.analyticsservice.analysis.dto.";
    private static final String RECEIPTS = "from ReceiptSnapshot r";
    private static final String ITEMS = "from ReceiptSnapshotItem i join i.receipt r";
    private static final String ITEM_AMOUNT = "sum(i.price * i.quantity)";
    private static final String CATEGORY = "coalesce(i.category, '" + UNCATEGORIZED + "')";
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
    }
}
