package com.backend.analyticsservice.snapshot;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReceiptSnapshotRepository extends JpaRepository<ReceiptSnapshot, Long> {

    List<ReceiptSnapshot> findByUserId(Long userId);
}
