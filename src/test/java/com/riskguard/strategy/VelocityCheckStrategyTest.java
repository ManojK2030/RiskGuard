package com.riskguard.strategy;

import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.ScoringRule;
import com.riskguard.repository.RiskEntityRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VelocityCheckStrategyTest {

    @Mock private RiskEntityRepository riskEntityRepository;
    @InjectMocks private VelocityCheckStrategy strategy;

    private final ScoringRule maxFivePerDay = ScoringRule.builder().thresholdValue(BigDecimal.valueOf(5)).build();
    private final RiskEntity entity = RiskEntity.builder().sourceAccount("ACC-1").build();

    @Test
    void scoresZero_whenWithinLimit() {
        when(riskEntityRepository.countBySourceAccountAndCreatedAtAfter(eq("ACC-1"), any())).thenReturn(5L);
        assertThat(strategy.calculateScore(entity, maxFivePerDay)).isZero();
    }

    @Test
    void scoreGrowsWithExcess_andIsCappedAt100() {
        when(riskEntityRepository.countBySourceAccountAndCreatedAtAfter(eq("ACC-1"), any())).thenReturn(7L);
        assertThat(strategy.calculateScore(entity, maxFivePerDay)).isEqualTo(70); // 40 + 2 * 15

        when(riskEntityRepository.countBySourceAccountAndCreatedAtAfter(eq("ACC-1"), any())).thenReturn(50L);
        assertThat(strategy.calculateScore(entity, maxFivePerDay)).isEqualTo(100);
    }
}
