package com.riskguard.controller;

import com.riskguard.dto.PageResponse;
import com.riskguard.dto.RiskEntityRequest;
import com.riskguard.dto.RiskEntityResponse;
import com.riskguard.dto.RiskScoreResponse;
import com.riskguard.dto.ScoringResultResponse;
import com.riskguard.entity.RiskEntity;
import com.riskguard.service.RiskEntityService;
import com.riskguard.service.ScoringService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/risk-entities")
@RequiredArgsConstructor
@Tag(name = "Risk Entities", description = "Submit, list, score and manage risk entities")
public class RiskEntityController {

    private final RiskEntityService riskEntityService;
    private final ScoringService scoringService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ANALYST', 'ADMIN')")
    @Operation(summary = "Submit a new entity for screening (status PENDING)")
    public ResponseEntity<RiskEntityResponse> submit(@Valid @RequestBody RiskEntityRequest request,
                                                     Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(riskEntityService.submit(request, authentication));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST', 'VIEWER')")
    @Operation(summary = "List entities (paginated), optionally filtered by status")
    public ResponseEntity<PageResponse<RiskEntityResponse>> getAll(
            @RequestParam(required = false) RiskEntity.Status status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(riskEntityService.getAll(status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST', 'VIEWER')")
    @Operation(summary = "Get one entity by id")
    public ResponseEntity<RiskEntityResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(riskEntityService.getById(id));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Manually override an entity's status (Admin)")
    public ResponseEntity<RiskEntityResponse> updateStatus(@PathVariable Long id,
                                                           @RequestParam RiskEntity.Status status,
                                                           Authentication authentication) {
        return ResponseEntity.ok(riskEntityService.updateStatus(id, status, authentication));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Soft-delete an entity (Admin)")
    public ResponseEntity<Void> softDelete(@PathVariable Long id, Authentication authentication) {
        riskEntityService.softDelete(id, authentication);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/score")
    @PreAuthorize("hasAnyRole('ANALYST', 'ADMIN')")
    @Operation(summary = "Run all active scoring rules against the entity")
    public ResponseEntity<ScoringResultResponse> scoreEntity(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(scoringService.scoreEntity(id, authentication));
    }

    @GetMapping("/{id}/scores")
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST', 'VIEWER')")
    @Operation(summary = "Score history of an entity, newest first")
    public ResponseEntity<List<RiskScoreResponse>> getScoreHistory(@PathVariable Long id) {
        return ResponseEntity.ok(scoringService.getScoreHistory(id));
    }
}
