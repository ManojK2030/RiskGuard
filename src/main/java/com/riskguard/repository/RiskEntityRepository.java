package com.riskguard.repository;

import com.riskguard.entity.RiskEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RiskEntityRepository extends JpaRepository<RiskEntity, Long> {

    // @EntityGraph makes Hibernate JOIN-fetch the submitter in the same query.
    // Without it, mapping each row to a DTO (which reads submittedBy.username)
    // fires one extra SELECT per row - the classic N+1 problem.
    @EntityGraph(attributePaths = "submittedBy")
    Page<RiskEntity> findByDeletedFalse(Pageable pageable);

    @EntityGraph(attributePaths = "submittedBy")
    Page<RiskEntity> findByStatusAndDeletedFalse(RiskEntity.Status status, Pageable pageable);

    @EntityGraph(attributePaths = "submittedBy")
    Optional<RiskEntity> findByIdAndDeletedFalse(Long id);

    long countByDeletedFalse();

    // One GROUP BY query instead of one COUNT query per status.
    @Query("select e.status, count(e) from RiskEntity e where e.deleted = false group by e.status")
    List<Object[]> countByStatus();

    // Backed by the composite index (source_account, created_at).
    long countBySourceAccountAndCreatedAtAfter(String sourceAccount, LocalDateTime after);
}
