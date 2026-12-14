package com.riskguard.strategy;

import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.ScoringRule;
import com.riskguard.repository.RiskEntityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class VelocityCheckStrategy implements ScoringStrategy {

    private final RiskEntityRepository riskEntityRepository;

    @Override
    public int calculateScore(RiskEntity entity, ScoringRule rule) {
        if (entity.getSourceAccount() == null || rule.getThresholdValue() == null) return 0;

        // thresholdValue = max entities allowed from one source account in 24h
        // (the count includes the entity being scored).
        LocalDateTime windowStart = LocalDateTime.now().minusHours(24);
        long recentCount = riskEntityRepository
                .countBySourceAccountAndCreatedAtAfter(entity.getSourceAccount(), windowStart);

        int maxAllowed = rule.getThresholdValue().intValue();
        if (recentCount <= maxAllowed) return 0;

        int excess = (int) (recentCount - maxAllowed);
        return Math.min(100, 40 + excess * 15);
    }

    @Override
    public String getRuleType() {
        return "VELOCITY_CHECK";
    }
}