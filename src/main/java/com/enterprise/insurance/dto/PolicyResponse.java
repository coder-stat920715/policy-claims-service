package com.enterprise.insurance.dto;

import com.enterprise.insurance.domain.Policy;
import com.enterprise.insurance.domain.PolicyStatus;
import com.enterprise.insurance.domain.PolicyType;
import com.enterprise.insurance.util.PiiMaskingUtil;
import java.math.BigDecimal;
import java.time.Instant;

public record PolicyResponse(
        String policyNumber,
        String holderName,
        String ssnLastFour,
        PolicyType policyType,
        BigDecimal coverageAmount,
        PolicyStatus status,
        Instant createdAt) {

    /** Used for reads: every PII field is masked. */
    public static PolicyResponse masked(Policy p) {
        return build(p, PiiMaskingUtil.maskPolicyNumber(p.getPolicyNumber()));
    }

    /** Used once at issuance so the issuer receives the usable policy number; other PII stays masked. */
    public static PolicyResponse issued(Policy p) {
        return build(p, p.getPolicyNumber());
    }

    private static PolicyResponse build(Policy p, String policyNumber) {
        return new PolicyResponse(
                policyNumber,
                PiiMaskingUtil.maskName(p.getHolderName()),
                PiiMaskingUtil.maskSsn(p.getSsnLastFour()),
                p.getPolicyType(),
                p.getCoverageAmount(),
                p.getStatus(),
                p.getCreatedAt());
    }
}
