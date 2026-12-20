package com.example.foodmed.repository;

import com.example.foodmed.entity.ScanRecord;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ScanRecordRepository extends JpaRepository<ScanRecord, Long> {
    Page<ScanRecord> findByUserId(Long userId, Pageable pageable);

    Optional<ScanRecord> findByIdAndUserId(Long id, Long userId);

    @Modifying
    @Query("delete from ScanRecord scan where scan.id = :id and scan.user.id = :userId")
    int deleteOwned(Long id, Long userId);
}
