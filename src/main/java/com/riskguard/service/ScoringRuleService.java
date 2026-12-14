package com.riskguard.service;

import com.riskguard.dto.ScoringRuleRequest;
import com.riskguard.dto.ScoringRuleResponse;
import com.riskguard.entity.ScoringRule;
import com.riskguard.exception.ResourceNotFoundException;
import com.riskguard.repository.ScoringRuleRepository;
import com.riskguard.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Admin-managed rule configuration: change scoring behaviour without redeploying. */
@Service
@RequiredArgsConstructor
public class ScoringRuleService {

    private final ScoringRuleRepository scoringRuleRepository;
    private final ScoringService scoringService;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public List<ScoringRuleResponse> getAll() {
        return scoringRuleRepository.findAll().stream().map(ScoringRuleResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public ScoringRuleResponse getById(Long id) {
        return ScoringRuleResponse.fromEntity(find(id));
    }

    @Transactional
    public ScoringRuleResponse create(ScoringRuleRequest request, Authentication authentication) {
        ScoringRule rule = new ScoringRule();
        apply(request, rule);
        ScoringRule saved = scoringRuleRepository.save(rule);
        auditService.log("RULE_CREATED", currentUser.from(authentication), null, describe(saved));
        return ScoringRuleResponse.fromEntity(saved);
    }

    @Transactional
    public ScoringRuleResponse update(Long id, ScoringRuleRequest request, Authentication authentication) {
        ScoringRule rule = find(id);
        apply(request, rule);
        auditService.log("RULE_UPDATED", currentUser.from(authentication), null, describe(rule));
        return ScoringRuleResponse.fromEntity(rule);
    }

    @Transactional
    public void delete(Long id, Authentication authentication) {
        ScoringRule rule = find(id);
        scoringRuleRepository.delete(rule);
        auditService.log("RULE_DELETED", currentUser.from(authentication), null, describe(rule));
    }

    private void apply(ScoringRuleRequest request, ScoringRule rule) {
        String ruleType = request.getRuleType().trim().toUpperCase();
        if (!scoringService.supportedRuleTypes().contains(ruleType)) {
            throw new IllegalArgumentException("Unknown ruleType '" + request.getRuleType()
                    + "'. Supported: " + scoringService.supportedRuleTypes());
        }
        rule.setRuleName(request.getRuleName());
        rule.setRuleType(ruleType);
        rule.setThresholdValue(request.getThresholdValue());
        rule.setWeight(request.getWeight());
        rule.setActive(request.getActive());
    }

    private ScoringRule find(Long id) {
        return scoringRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scoring rule not found: " + id));
    }

    private String describe(ScoringRule rule) {
        return "Rule #" + rule.getId() + " '" + rule.getRuleName() + "' (" + rule.getRuleType()
                + ", threshold=" + rule.getThresholdValue() + ", weight=" + rule.getWeight()
                + ", active=" + rule.getActive() + ")";
    }
}
