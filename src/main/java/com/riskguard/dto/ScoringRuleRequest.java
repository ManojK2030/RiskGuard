package com.riskguard.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ScoringRuleRequest {

    @NotBlank
    @Size(max = 100)
    private String ruleName;

    // Must match a registered ScoringStrategy, e.g. THRESHOLD_CHECK
    @NotBlank
    private String ruleType;

    @DecimalMin(value = "0.0", inclusive = true)
    private BigDecimal thresholdValue;

    @NotNull
    @DecimalMin(value = "0.01")
    @DecimalMax(value = "999.99")
    private BigDecimal weight;

    @NotNull
    private Boolean active;
}
