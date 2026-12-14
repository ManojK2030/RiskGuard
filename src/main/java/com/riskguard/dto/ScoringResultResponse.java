package com.riskguard.dto;

import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.RiskScore;

import java.util.List;

/** Result of one scoring run: the weighted overall score plus each strategy's breakdown. */
public record ScoringResultResponse(
        Long entityId,
        int overallScore,
        RiskScore.RiskLevel overallRiskLevel,
        RiskEntity.Status newStatus,
        List<RiskScoreResponse> breakdown) {
}
