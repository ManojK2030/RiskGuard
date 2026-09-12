package com.riskguard.service;

import com.riskguard.dto.RiskEntityRequest;
import com.riskguard.dto.RiskEntityResponse;
import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.User;
import com.riskguard.repository.RiskEntityRepository;
import com.riskguard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import com.riskguard.service.AuditService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RiskEntityService {

    private final RiskEntityRepository riskEntityRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public RiskEntityResponse submit(RiskEntityRequest request, Authentication authentication) {
        // authentication.getName() returns the username - populated by our
        // JwtAuthenticationFilter back in piece 4. This is how a controller
        // knows "who is making this request" without the client explicitly
        // sending their own user ID (which they could lie about).
        User submitter = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));

        RiskEntity entity = RiskEntity.builder()
                .entityType(request.getEntityType())
                .referenceId(request.getReferenceId())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .sourceAccount(request.getSourceAccount())
                .destinationAccount(request.getDestinationAccount())
                .submittedBy(submitter)
                .build();   // status defaults to PENDING via @Builder.Default

        RiskEntity saved = riskEntityRepository.save(entity);
     // inside submit(), right after riskEntityRepository.save(entity):
        auditService.log("ENTITY_SUBMITTED", submitter, saved, "Entity type: " + saved.getEntityType(), null);
        return RiskEntityResponse.fromEntity(saved);
    }

    public RiskEntityResponse getById(Long id) {
        RiskEntity entity = riskEntityRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Risk entity not found: " + id));
        return RiskEntityResponse.fromEntity(entity);
    }

    public List<RiskEntityResponse> getAll() {
        return riskEntityRepository.findAll().stream()
                .map(RiskEntityResponse::fromEntity)
                .toList();
    }

    public List<RiskEntityResponse> getByStatus(RiskEntity.Status status) {
        return riskEntityRepository.findByStatus(status).stream()
                .map(RiskEntityResponse::fromEntity)
                .toList();
    }
    public RiskEntityResponse updateStatus(Long id, RiskEntity.Status newStatus) {
        RiskEntity entity = riskEntityRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Risk entity not found: " + id));
        entity.setStatus(newStatus);
        RiskEntity saved = riskEntityRepository.save(entity);
        return RiskEntityResponse.fromEntity(saved);
    }

    public void softDelete(Long id) {
        RiskEntity entity = riskEntityRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Risk entity not found: " + id));
        entity.setStatus(RiskEntity.Status.CLEARED);  // reusing CLEARED as our "removed" state
        riskEntityRepository.save(entity);
    }
}