package com.riskguard.dto;

import com.riskguard.entity.RiskEntity;

import java.util.Map;

public record DashboardSummaryResponse(long totalEntities,
                                       Map<RiskEntity.Status, Long> entitiesByStatus,
                                       long activeScoringRules) {
}
