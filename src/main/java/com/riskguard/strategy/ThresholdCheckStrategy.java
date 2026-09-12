package com.riskguard.strategy;

import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.ScoringRule;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class ThresholdCheckStrategy implements ScoringStrategy {

    @Override
    public int calculateScore(RiskEntity entity, ScoringRule rule) {
        if (entity.getAmount() == null || rule.getThresholdValue() == null) return 0;

        BigDecimal amount = entity.getAmount();
        BigDecimal threshold = rule.getThresholdValue();

        if (amount.compareTo(threshold) <= 0) return 0;

        // Score scales with how far over the threshold it is, capped at 100.
        BigDecimal excessRatio = amount.subtract(threshold)
                .divide(threshold, 4, java.math.RoundingMode.HALF_UP);
        int score = Math.min(100, 50 + excessRatio.multiply(BigDecimal.valueOf(50)).intValue());
        return score;
    }

    @Override
    public String getRuleType() {
        return "THRESHOLD_CHECK";
    }
}