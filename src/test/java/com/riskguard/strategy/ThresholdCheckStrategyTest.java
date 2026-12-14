package com.riskguard.strategy;

import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.ScoringRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ThresholdCheckStrategyTest {

    private final ThresholdCheckStrategy strategy = new ThresholdCheckStrategy();

    @Test
    void scoresZero_whenAmountBelowThreshold() {
        RiskEntity entity = RiskEntity.builder().amount(BigDecimal.valueOf(500)).build();
        ScoringRule rule = ScoringRule.builder().thresholdValue(BigDecimal.valueOf(1000)).build();

        int score = strategy.calculateScore(entity, rule);

        assertThat(score).isZero();
    }

    @Test
    void scoresAboveZero_whenAmountExceedsThreshold() {
        RiskEntity entity = RiskEntity.builder().amount(BigDecimal.valueOf(15000)).build();
        ScoringRule rule = ScoringRule.builder().thresholdValue(BigDecimal.valueOf(10000)).build();

        int score = strategy.calculateScore(entity, rule);

        assertThat(score).isGreaterThan(0).isLessThanOrEqualTo(100);
    }

    @Test
    void scoresHundred_whenAmountIsDoubleTheThresholdOrMore() {
        RiskEntity entity = RiskEntity.builder().amount(BigDecimal.valueOf(50000)).build();
        ScoringRule rule = ScoringRule.builder().thresholdValue(BigDecimal.valueOf(10000)).build();

        assertThat(strategy.calculateScore(entity, rule)).isEqualTo(100);
    }

    @Test
    void doesNotDivideByZero_whenThresholdIsZero() {
        RiskEntity entity = RiskEntity.builder().amount(BigDecimal.valueOf(1)).build();
        ScoringRule rule = ScoringRule.builder().thresholdValue(BigDecimal.ZERO).build();

        assertThat(strategy.calculateScore(entity, rule)).isEqualTo(100);
    }

    @Test
    void returnsCorrectRuleType() {
        assertThat(strategy.getRuleType()).isEqualTo("THRESHOLD_CHECK");
    }
}