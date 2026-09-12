package com.riskguard.dto;

import com.riskguard.entity.RiskScore;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class RiskScoreResponse {
    private Long id;
    private String strategyUsed;
    private Integer score;
    private RiskScore.RiskLevel riskLevel;
    private LocalDateTime scoredAt;

    public static RiskScoreResponse fromEntity(RiskScore rs) {
        return RiskScoreResponse.builder()
                .id(rs.getId())
                .strategyUsed(rs.getStrategyUsed())
                .score(rs.getScore())
                .riskLevel(rs.getRiskLevel())
                .scoredAt(rs.getScoredAt())
                .build();
    }
}