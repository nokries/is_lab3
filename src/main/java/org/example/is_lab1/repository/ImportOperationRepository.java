package org.example.is_lab1.repository;

import org.example.is_lab1.models.entity.ImportOperation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ImportOperationRepository extends JpaRepository<ImportOperation, Long> {
    Page<ImportOperation> findByUserId(Long userId, Pageable pageable);

    @Query("SELECT o FROM ImportOperation o WHERE o.status = org.example.is_lab1.models.entity.ImportStatus.IN_PROGRESS "
            + "AND o.xaStatus IN (org.example.is_lab1.models.entity.XaStatus.ACTIVE, org.example.is_lab1.models.entity.XaStatus.PREPARED) "
            + "AND o.startTime < :before")
    List<ImportOperation> findStale(@Param("before") LocalDateTime before);

    List<ImportOperation> findByFileOrphanedTrue();
}
