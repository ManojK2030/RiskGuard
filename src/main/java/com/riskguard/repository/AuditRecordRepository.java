package com.riskguard.repository;

import com.riskguard.entity.AuditRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditRecordRepository extends JpaRepository<AuditRecord, Long> {

    @EntityGraph(attributePaths = "performedBy")
    Page<AuditRecord> findAllBy(Pageable pageable);

    @EntityGraph(attributePaths = "performedBy")
    List<AuditRecord> findByEntityIdOrderByTimestampDesc(Long entityId);
}
