package com.backend.analyticsservice.snapshot;

import com.backend.analyticsservice.analysis.dto.CategorySpendDto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReceiptSnapshotItemRepository extends JpaRepository<ReceiptSnapshotItem, Long> {

    @Query("""
            select new com.backend.analyticsservice.analysis.dto.CategorySpendDto(
                coalesce(i.category, 'Uncategorized'), sum(i.price * i.quantity), count(i)
            )
            from ReceiptSnapshotItem i
            where i.receipt.userId = :userId
            group by i.category
            order by sum(i.price * i.quantity) desc
            """)
    List<CategorySpendDto> sumSpendingByCategory(@Param("userId") Long userId);
}
