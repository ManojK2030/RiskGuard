package com.riskguard.service;

import com.riskguard.dto.DashboardSummaryResponse;
import com.riskguard.entity.RiskEntity;
import com.riskguard.repository.RiskEntityRepository;
import com.riskguard.repository.ScoringRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final RiskEntityRepository riskEntityRepository;
    private final ScoringRuleRepository scoringRuleRepository;

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary() {
        Map<RiskEntity.Status, Long> byStatus = new EnumMap<>(RiskEntity.Status.class);
        for (RiskEntity.Status s : RiskEntity.Status.values()) {
            byStatus.put(s, 0L); // every status present in the response, even with 0 rows
        }
        for (Object[] row : riskEntityRepository.countByStatus()) {
            byStatus.put((RiskEntity.Status) row[0], (Long) row[1]);
        }
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        return new DashboardSummaryResponse(total, byStatus, scoringRuleRepository.countByActiveTrue());
    }
}
