package com.backend.kvitt.receipt;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {

    @Query("""
            SELECT DISTINCT r
            FROM Receipt r
            LEFT JOIN FETCH r.items
            WHERE r.user.id = :userId
            """)
    List<Receipt> findByUserId(Long userId);
}