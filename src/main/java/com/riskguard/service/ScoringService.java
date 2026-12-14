package com.riskguard.service;

import com.riskguard.dto.RiskScoreResponse;
import com.riskguard.dto.ScoringResultResponse;
import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.RiskScore;
import com.riskguard.entity.ScoringRule;
import com.riskguard.repository.RiskScoreRepository;
import com.riskguard.security.CurrentUser;
import com.riskguard.repository.ScoringRuleRepository;
import com.riskguard.strategy.ScoringStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ScoringService {

    /** Overall score at or above this flags the entity for review. */
    static final int FLAG_THRESHOLD = 70;

    private final Map<String, ScoringStrategy> strategyMap;
    private final RiskEntityService riskEntityService;
    private final ScoringRuleRepository scoringRuleRepository;
    private final RiskScoreRepository riskScoreRepository;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    // Spring injects EVERY bean implementing ScoringStrategy into this list
    // automatically - this is the payoff of the Strategy pattern. Add a 4th
    // strategy class and it shows up here with zero changes to this service.
    public ScoringService(List<ScoringStrategy> strategies,
                          RiskEntityService riskEntityService,
                          ScoringRuleRepository scoringRuleRepository,
                          RiskScoreRepository riskScoreRepository,
                          AuditService auditService,
                          CurrentUser currentUser) {
        // toMap throws on duplicate keys: two strategies claiming the same
        // rule type is a programming error and should fail at startup.
        this.strategyMap = strategies.stream()
                .collect(Collectors.toMap(ScoringStrategy::getRuleType, Function.identity()));
        this.riskEntityService = riskEntityService;
        this.scoringRuleRepository = scoringRuleRepository;
        this.riskScoreRepository = riskScoreRepository;
        this.auditService = auditService;
        this.currentUser = currentUser;
    }

    public Set<String> supportedRuleTypes() {
        return strategyMap.keySet();
    }

    /**
     * Runs every active rule against the entity and combines the results as a
     * weighted average: overall = sum(score_i * weight_i) / sum(weight_i).
     * One transaction: either all scores + the new status + the audit row are
     * saved, or none are.
     */
    @Transactional
    public ScoringResultResponse scoreEntity(Long entityId, Authentication authentication) {
        RiskEntity entity = riskEntityService.findActive(entityId);
        List<ScoringRule> activeRules = scoringRuleRepository.findByActiveTrue();

        BigDecimal weightedSum = BigDecimal.ZERO;
        BigDecimal totalWeight = BigDecimal.ZERO;
        List<RiskScore> scores = new ArrayList<>();

        for (ScoringRule rule : activeRules) {
            ScoringStrategy strategy = strategyMap.get(rule.getRuleType());
            if (strategy == null) continue; // rule type with no strategy - skip, don't crash

            int rawScore = strategy.calculateScore(entity, rule);
            // BigDecimal, not intValue(): a weight of 1.5 must count as 1.5, not 1.
            weightedSum = weightedSum.add(rule.getWeight().multiply(BigDecimal.valueOf(rawScore)));
            totalWeight = totalWeight.add(rule.getWeight());

            scores.add(RiskScore.builder()
                    .riskEntity(entity)
                    .strategyUsed(rule.getRuleType())
                    .score(rawScore)
                    .riskLevel(classifyRiskLevel(rawScore))
                    .build());
        }
        List<RiskScore> saved = riskScoreRepository.saveAll(scores); // batched inserts

        int overallScore = totalWeight.signum() == 0 ? 0
                : weightedSum.divide(totalWeight, 0, RoundingMode.HALF_UP).intValue();
        RiskEntity.Status newStatus = overallScore >= FLAG_THRESHOLD
                ? RiskEntity.Status.FLAGGED
                : RiskEntity.Status.SCORED;
        entity.setStatus(newStatus);

        auditService.log("SCORE_CALCULATED", currentUser.from(authentication), entity,
                "Overall score: " + overallScore + ", new status: " + newStatus);

        return new ScoringResultResponse(entity.getId(), overallScore, classifyRiskLevel(overallScore),
                newStatus, saved.stream().map(RiskScoreResponse::fromEntity).toList());
    }

    @Transactional(readOnly = true)
    public List<RiskScoreResponse> getScoreHistory(Long entityId) {
        riskEntityService.findActive(entityId); // 404 if missing/deleted
        return riskScoreRepository.findByRiskEntityIdOrderByScoredAtDesc(entityId).stream()
                .map(RiskScoreResponse::fromEntity)
                .toList();
    }

    static RiskScore.RiskLevel classifyRiskLevel(int score) {
        if (score >= 80) return RiskScore.RiskLevel.CRITICAL;
        if (score >= 60) return RiskScore.RiskLevel.HIGH;
        if (score >= 30) return RiskScore.RiskLevel.MEDIUM;
        return RiskScore.RiskLevel.LOW;
    }
}
