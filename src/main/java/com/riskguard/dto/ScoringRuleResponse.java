package com.riskguard.dto;

import com.riskguard.entity.ScoringRule;

import java.math.BigDecimal;

public record ScoringRuleResponse(Long id, String ruleName, String ruleType,
                                  BigDecimal thresholdValue, BigDecimal weight, Boolean active) {

    public static ScoringRuleResponse fromEntity(ScoringRule rule) {
        return new ScoringRuleResponse(rule.getId(), rule.getRuleName(), rule.getRuleType(),
                rule.getThresholdValue(), rule.getWeight(), rule.getActive());
    }
}
