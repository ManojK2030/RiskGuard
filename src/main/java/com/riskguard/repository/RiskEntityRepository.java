package com.riskguard.repository;

import com.riskguard.entity.RiskEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RiskEntityRepository extends JpaRepository<RiskEntity, Long> {

    List<RiskEntity> findByStatus(RiskEntity.Status status);

    List<RiskEntity> findBySubmittedById(Long userId);

    long countBySourceAccountAndCreatedAtAfter(String sourceAccount, java.time.LocalDateTime after);
}