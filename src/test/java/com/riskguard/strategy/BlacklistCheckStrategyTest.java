package com.riskguard.strategy;

import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.ScoringRule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BlacklistCheckStrategyTest {

    private final BlacklistCheckStrategy strategy = new BlacklistCheckStrategy();
    private final ScoringRule rule = ScoringRule.builder().build();

    @Test
    void scoresHundred_whenSourceAccountIsBlacklisted() {
        RiskEntity entity = RiskEntity.builder().sourceAccount("ACC-FRAUD-99").destinationAccount("ACC-1").build();
        assertThat(strategy.calculateScore(entity, rule)).isEqualTo(100);
    }

    @Test
    void scoresHundred_whenDestinationAccountIsBlacklisted() {
        RiskEntity entity = RiskEntity.builder().sourceAccount("ACC-1").destinationAccount("ACC-BLACKLISTED-1").build();
        assertThat(strategy.calculateScore(entity, rule)).isEqualTo(100);
    }

    @Test
    void scoresZero_forCleanOrMissingAccounts() {
        assertThat(strategy.calculateScore(RiskEntity.builder().sourceAccount("ACC-1").build(), rule)).isZero();
        assertThat(strategy.calculateScore(RiskEntity.builder().build(), rule)).isZero();
    }
}
