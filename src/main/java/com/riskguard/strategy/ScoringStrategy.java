package com.riskguard.strategy;

import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.ScoringRule;

public interface ScoringStrategy {

    /**
     * Calculates a risk score (0-100) for the given entity, based on this
     * rule's configuration (threshold, weight, etc).
     */
    int calculateScore(RiskEntity entity, ScoringRule rule);

    /**
     * The rule_type string (from scoring_rules table) this strategy handles,
     * e.g. "THRESHOLD_CHECK". Used to match a ScoringRule to its implementation.
     */
    String getRuleType();
}