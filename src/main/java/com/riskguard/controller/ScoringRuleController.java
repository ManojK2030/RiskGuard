package com.riskguard.controller;

import com.riskguard.dto.ScoringRuleRequest;
import com.riskguard.dto.ScoringRuleResponse;
import com.riskguard.service.ScoringRuleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/scoring-rules")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")   // class-level: every endpoint here is Admin-only
@Tag(name = "Scoring Rules", description = "Configure scoring rules without redeploying (Admin)")
public class ScoringRuleController {

    private final ScoringRuleService scoringRuleService;

    @GetMapping
    public ResponseEntity<List<ScoringRuleResponse>> getAll() {
        return ResponseEntity.ok(scoringRuleService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ScoringRuleResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(scoringRuleService.getById(id));
    }

    @PostMapping
    public ResponseEntity<ScoringRuleResponse> create(@Valid @RequestBody ScoringRuleRequest request,
                                                      Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(scoringRuleService.create(request, authentication));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ScoringRuleResponse> update(@PathVariable Long id,
                                                      @Valid @RequestBody ScoringRuleRequest request,
                                                      Authentication authentication) {
        return ResponseEntity.ok(scoringRuleService.update(id, request, authentication));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
        scoringRuleService.delete(id, authentication);
        return ResponseEntity.noContent().build();
    }
}
