package com.riskguard.service;

import com.riskguard.dto.PageResponse;
import com.riskguard.dto.RiskEntityRequest;
import com.riskguard.dto.RiskEntityResponse;
import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.User;
import com.riskguard.exception.ResourceNotFoundException;
import com.riskguard.repository.RiskEntityRepository;
import com.riskguard.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RiskEntityService {

    private final RiskEntityRepository riskEntityRepository;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    @Transactional
    public RiskEntityResponse submit(RiskEntityRequest request, Authentication authentication) {
        User submitter = currentUser.from(authentication);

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
        auditService.log("ENTITY_SUBMITTED", submitter, saved, "Entity type: " + saved.getEntityType());
        return RiskEntityResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public RiskEntityResponse getById(Long id) {
        return RiskEntityResponse.fromEntity(findActive(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<RiskEntityResponse> getAll(RiskEntity.Status status, Pageable pageable) {
        Page<RiskEntity> page = (status == null)
                ? riskEntityRepository.findByDeletedFalse(pageable)
                : riskEntityRepository.findByStatusAndDeletedFalse(status, pageable);
        return PageResponse.from(page, RiskEntityResponse::fromEntity);
    }

    /** Manual override by an ADMIN, e.g. clearing a FLAGGED entity after review. */
    @Transactional
    public RiskEntityResponse updateStatus(Long id, RiskEntity.Status newStatus, Authentication authentication) {
        RiskEntity entity = findActive(id);
        RiskEntity.Status oldStatus = entity.getStatus();
        entity.setStatus(newStatus);   // managed entity: flushed on commit, no save() needed

        auditService.log("STATUS_OVERRIDDEN", currentUser.from(authentication), entity,
                oldStatus + " -> " + newStatus);
        return RiskEntityResponse.fromEntity(entity);
    }

    @Transactional
    public void softDelete(Long id, Authentication authentication) {
        RiskEntity entity = findActive(id);
        entity.setDeleted(true);
        auditService.log("ENTITY_DELETED", currentUser.from(authentication), entity, "Soft delete");
    }

    RiskEntity findActive(Long id) {
        return riskEntityRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Risk entity not found: " + id));
    }
}
