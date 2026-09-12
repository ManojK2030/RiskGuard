package com.riskguard.dto;

import com.riskguard.entity.RiskEntity;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RiskEntityRequest {

    @NotNull
    private RiskEntity.EntityType entityType;

    private String referenceId;

    @DecimalMin(value = "0.0", inclusive = true, message = "Amount cannot be negative")
    private BigDecimal amount;

    private String currency;
    private String sourceAccount;
    private String destinationAccount;
}