package com.riskguard.service;

import com.riskguard.dto.RiskScoreResponse;
import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.RiskScore;
import com.riskguard.entity.ScoringRule;
import com.riskguard.repository.RiskEntityRepository;
import com.riskguard.repository.RiskScoreRepository;
import com.riskguard.repository.ScoringRuleRepository;
import com.riskguard.strategy.ScoringStrategy;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import com.riskguard.service.AuditService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ScoringService {

    // Spring injects EVERY bean implementing ScoringStrategy into this list
    // automatically - this is the payoff of the pattern. Add a 4th strategy
    // class later, and it shows up here with zero changes to this service.
    private final List<ScoringStrategy> strategies;
    private final AuditService auditService;
    private final RiskEntityRepository riskEntityRepository;
    private final ScoringRuleRepository scoringRuleRepository;
    private final RiskScoreRepository riskScoreRepository;

    private Map<String, ScoringStrategy> strategyMap;

    @PostConstruct
    void buildStrategyMap() {
        strategyMap = strategies.stream()
                .collect(Collectors.toMap(ScoringStrategy::getRuleType, Function.identity()));
    }

    public List<RiskScoreResponse> scoreEntity(Long entityId) {
        RiskEntity entity = riskEntityRepository.findById(entityId)
                .orElseThrow(() -> new IllegalArgumentException("Risk entity not found: " + entityId));

        List<ScoringRule> activeRules = scoringRuleRepository.findByActiveTrue();

        int totalWeightedScore = 0;
        int totalWeight = 0;
        List<RiskScore> savedScores = new java.util.ArrayList<>();

        for (ScoringRule rule : activeRules) {
            ScoringStrategy strategy = strategyMap.get(rule.getRuleType());
            if (strategy == null) continue; // unknown rule type - skip, don't crash

            int rawScore = strategy.calculateScore(entity, rule);
            int weight = rule.getWeight().intValue();
            totalWeightedScore += rawScore * weight;
            totalWeight += weight;

            RiskScore riskScore = RiskScore.builder()
                    .riskEntity(entity)
                    .strategyUsed(rule.getRuleType())
                    .score(rawScore)
                    .riskLevel(classifyRiskLevel(rawScore))
                    .build();
            savedScores.add(riskScoreRepository.save(riskScore));
        }

        int overallScore = totalWeight == 0 ? 0 : totalWeightedScore / totalWeight;
        RiskEntity.Status newStatus = overallScore >= 70
                ? RiskEntity.Status.FLAGGED
                : RiskEntity.Status.SCORED;
        entity.setStatus(newStatus);
        riskEntityRepository.save(entity);
     // inside scoreEntity(), after entity.setStatus(newStatus); riskEntityRepository.save(entity);
        auditService.log("SCORE_CALCULATED", entity.getSubmittedBy(), entity,
                "Overall score: " + overallScore + ", new status: " + newStatus, null);

        return savedScores.stream().map(RiskScoreResponse::fromEntity).toList();
    }

    private RiskScore.RiskLevel classifyRiskLevel(int score) {
        if (score >= 80) return RiskScore.RiskLevel.CRITICAL;
        if (score >= 60) return RiskScore.RiskLevel.HIGH;
        if (score >= 30) return RiskScore.RiskLevel.MEDIUM;
        return RiskScore.RiskLevel.LOW;
    }
}