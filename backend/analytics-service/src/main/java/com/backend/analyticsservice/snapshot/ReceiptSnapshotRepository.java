package com.backend.analyticsservice.snapshot;

import com.backend.analyticsservice.analysis.dto.MonthlySpendDto;
import com.backend.analyticsservice.analysis.dto.SpendingSummaryDto;
import com.backend.analyticsservice.analysis.dto.StoreSpendDto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReceiptSnapshotRepository extends JpaRepository<ReceiptSnapshot, Long> {

    List<ReceiptSnapshot> findByUserId(Long userId);

    @Query("""
            select new com.backend.analyticsservice.analysis.dto.SpendingSummaryDto(
                count(r), sum(r.totalAmount)
            )
            from ReceiptSnapshot r
            where r.userId = :userId
            """)
    SpendingSummaryDto sumSpendingSummary(@Param("userId") Long userId);

    @Query("""
            select new com.backend.analyticsservice.analysis.dto.StoreSpendDto(
                r.storeName, sum(r.totalAmount), count(r)
            )
            from ReceiptSnapshot r
            where r.userId = :userId
            group by r.storeName
            order by sum(r.totalAmount) desc
            """)
    List<StoreSpendDto> sumSpendingByStore(@Param("userId") Long userId);

    @Query("""
            select new com.backend.analyticsservice.analysis.dto.MonthlySpendDto(
                cast(function('to_char', r.receiptDate, 'YYYY-MM') as string), sum(r.totalAmount)
            )
            from ReceiptSnapshot r
            where r.userId = :userId
            group by cast(function('to_char', r.receiptDate, 'YYYY-MM') as string)
            order by cast(function('to_char', r.receiptDate, 'YYYY-MM') as string)
            """)
    List<MonthlySpendDto> sumSpendingByMonth(@Param("userId") Long userId);
}
