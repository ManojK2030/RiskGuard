package com.riskguard.dto;

import com.riskguard.entity.RiskEntity;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class RiskEntityResponse {
    private Long id;
    private RiskEntity.EntityType entityType;
    private String referenceId;
    private BigDecimal amount;
    private String currency;
    private String sourceAccount;
    private String destinationAccount;
    private String submittedByUsername;   // just the username, not the whole User object
    private RiskEntity.Status status;
    private LocalDateTime createdAt;

    // Static factory method: converts an entity into this response shape.
    // Keeps the "how do I turn a RiskEntity into a DTO" logic in one place,
    // instead of duplicating field-by-field mapping in every service method.
    public static RiskEntityResponse fromEntity(RiskEntity entity) {
        return RiskEntityResponse.builder()
                .id(entity.getId())
                .entityType(entity.getEntityType())
                .referenceId(entity.getReferenceId())
                .amount(entity.getAmount())

                .currency(entity.getCurrency())
                .sourceAccount(entity.getSourceAccount())
                .destinationAccount(entity.getDestinationAccount())
                .submittedByUsername(entity.getSubmittedBy().getUsername())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}