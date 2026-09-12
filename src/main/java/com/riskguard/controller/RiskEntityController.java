package com.riskguard.controller;

import com.riskguard.dto.RiskEntityRequest;
import com.riskguard.dto.RiskEntityResponse;
import com.riskguard.dto.RiskScoreResponse;
import com.riskguard.entity.RiskEntity;
import com.riskguard.service.RiskEntityService;
import com.riskguard.service.ScoringService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/risk-entities")
@RequiredArgsConstructor
public class RiskEntityController {

    private final RiskEntityService riskEntityService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ANALYST', 'ADMIN')")
    public ResponseEntity<RiskEntityResponse> submit(
            @Valid @RequestBody RiskEntityRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(riskEntityService.submit(request, authentication));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST', 'VIEWER')")
    public ResponseEntity<RiskEntityResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(riskEntityService.getById(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST', 'VIEWER')")
    public ResponseEntity<List<RiskEntityResponse>> getAll(
            @RequestParam(required = false) RiskEntity.Status status
    ) {
        if (status != null) {
            return ResponseEntity.ok(riskEntityService.getByStatus(status));
        }
        return ResponseEntity.ok(riskEntityService.getAll());
    }
    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RiskEntityResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam RiskEntity.Status status
    ) {
        return ResponseEntity.ok(riskEntityService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> softDelete(@PathVariable Long id) {
        riskEntityService.softDelete(id);
        return ResponseEntity.noContent().build();
    }
    
    private final ScoringService scoringService; // add this field + constructor param (Lombok handles it via @RequiredArgsConstructor)

    @PostMapping("/{id}/score")
    @PreAuthorize("hasAnyRole('ANALYST', 'ADMIN')")
    public ResponseEntity<List<RiskScoreResponse>> scoreEntity(@PathVariable Long id) {
        return ResponseEntity.ok(scoringService.scoreEntity(id));
    }
}