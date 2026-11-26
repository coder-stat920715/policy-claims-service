package com.enterprise.insurance.dto;

import com.enterprise.insurance.domain.PolicyType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record PolicyRequest(
        @NotBlank @Size(max = 120) String holderName,
        @NotBlank @Pattern(regexp = "^\\d{4}$", message = "must be exactly 4 digits") String ssnLastFour,
        @NotNull PolicyType policyType,
        @NotNull @Positive BigDecimal coverageAmount) {
}
