package com.enterprise.insurance.dto;

import com.enterprise.insurance.domain.ClaimStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ClaimResponse(
        String claimNumber,
        String policyNumber,
        BigDecimal claimAmount,
        LocalDate incidentDate,
        ClaimStatus status,
        int fraudRiskScore) {
}
