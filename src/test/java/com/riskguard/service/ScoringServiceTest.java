package com.riskguard.service;

import com.riskguard.dto.ScoringResultResponse;
import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.RiskScore;
import com.riskguard.entity.ScoringRule;
import com.riskguard.repository.RiskScoreRepository;
import com.riskguard.repository.ScoringRuleRepository;
import com.riskguard.security.CurrentUser;
import com.riskguard.strategy.ScoringStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ScoringServiceTest {

    private final RiskEntityService riskEntityService = mock(RiskEntityService.class);
    private final ScoringRuleRepository ruleRepository = mock(ScoringRuleRepository.class);
    private final RiskScoreRepository scoreRepository = mock(RiskScoreRepository.class);
    private final AuditService auditService = mock(AuditService.class);
    private final CurrentUser currentUser = mock(CurrentUser.class);
    private final Authentication auth = mock(Authentication.class);

    private RiskEntity entity;
    private ScoringService service;

    /** Strategy stub that always returns a fixed score - isolates the aggregation logic. */
    private static ScoringStrategy fixed(String type, int score) {
        return new ScoringStrategy() {
            public int calculateScore(RiskEntity e, ScoringRule r) { return score; }
            public String getRuleType() { return type; }
        };
    }

    private static ScoringRule rule(String type, String weight) {
        return ScoringRule.builder().ruleType(type).weight(new BigDecimal(weight)).active(true).build();
    }

    @BeforeEach
    void setUp() {
        entity = RiskEntity.builder().id(1L).build();
        when(riskEntityService.findActive(1L)).thenReturn(entity);
        when(scoreRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        service = new ScoringService(List.of(fixed("A", 100), fixed("B", 0)),
                riskEntityService, ruleRepository, scoreRepository, auditService, currentUser);
    }

    @Test
    void overallScore_isWeightedAverage_andRespectsFractionalWeights() {
        // (100 * 1.5 + 0 * 0.5) / (1.5 + 0.5) = 75 -> FLAGGED.
        // With the old intValue() weights this was (100*1 + 0*0) / 1 = 100.
        when(ruleRepository.findByActiveTrue()).thenReturn(List.of(rule("A", "1.5"), rule("B", "0.5")));

        ScoringResultResponse result = service.scoreEntity(1L, auth);

        assertThat(result.overallScore()).isEqualTo(75);
        assertThat(result.newStatus()).isEqualTo(RiskEntity.Status.FLAGGED);
        assertThat(result.overallRiskLevel()).isEqualTo(RiskScore.RiskLevel.HIGH);
        assertThat(result.breakdown()).hasSize(2);
        assertThat(entity.getStatus()).isEqualTo(RiskEntity.Status.FLAGGED);
    }

    @Test
    void belowFlagThreshold_marksEntityScored() {
        when(ruleRepository.findByActiveTrue()).thenReturn(List.of(rule("A", "1"), rule("B", "3")));

        ScoringResultResponse result = service.scoreEntity(1L, auth); // (100 + 0) / 4 = 25

        assertThat(result.overallScore()).isEqualTo(25);
        assertThat(result.newStatus()).isEqualTo(RiskEntity.Status.SCORED);
    }

    @Test
    void unknownRuleTypes_areSkipped_andAuditIsWritten() {
        when(ruleRepository.findByActiveTrue()).thenReturn(List.of(rule("A", "1"), rule("NOT_IMPLEMENTED", "5")));

        ScoringResultResponse result = service.scoreEntity(1L, auth);

        assertThat(result.overallScore()).isEqualTo(100);
        assertThat(result.breakdown()).hasSize(1);
        verify(auditService).log(eq("SCORE_CALCULATED"), any(), eq(entity), any());
    }

    @Test
    void noActiveRules_givesZeroScore() {
        when(ruleRepository.findByActiveTrue()).thenReturn(List.of());

        assertThat(service.scoreEntity(1L, auth).overallScore()).isZero();
    }
}
