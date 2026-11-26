package com.enterprise.insurance.service;

import com.enterprise.insurance.domain.Claim;
import com.enterprise.insurance.domain.ClaimStatus;
import com.enterprise.insurance.domain.Decision;
import com.enterprise.insurance.domain.Policy;
import com.enterprise.insurance.domain.PolicyStatus;
import com.enterprise.insurance.dto.ClaimRequest;
import com.enterprise.insurance.dto.ClaimResponse;
import com.enterprise.insurance.exception.BusinessRuleException;
import com.enterprise.insurance.exception.ClaimNotFoundException;
import com.enterprise.insurance.exception.PolicyNotFoundException;
import com.enterprise.insurance.repository.ClaimRepository;
import com.enterprise.insurance.repository.PolicyRepository;
import com.enterprise.insurance.util.PiiMaskingUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimService {

    private static final Logger log = LoggerFactory.getLogger(ClaimService.class);

    private final ClaimRepository claimRepository;
    private final PolicyRepository policyRepository;

    public ClaimService(ClaimRepository claimRepository, PolicyRepository policyRepository) {
        this.claimRepository = claimRepository;
        this.policyRepository = policyRepository;
    }

    @Transactional
    public ClaimResponse submit(ClaimRequest request) {
        Policy policy = policyRepository.findByPolicyNumber(request.policyNumber())
                .orElseThrow(PolicyNotFoundException::new);

        if (policy.getStatus() != PolicyStatus.ACTIVE) {
            throw new BusinessRuleException("Policy is not active");
        }
        if (request.claimAmount().compareTo(policy.getCoverageAmount()) > 0) {
            throw new BusinessRuleException("Claim amount exceeds policy coverage limit");
        }

        Claim claim = new Claim();
        claim.setClaimNumber("CLM-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase());
        claim.setPolicyId(policy.getId());
        claim.setClaimAmount(request.claimAmount());
        claim.setIncidentDate(request.incidentDate());
        claim.setDescription(request.description());
        claim.setStatus(ClaimStatus.SUBMITTED);
        claim.setFraudRiskScore(calculateFraudRisk(request.claimAmount(), policy));

        Claim saved = claimRepository.save(claim);
        log.info("Claim submitted claimNumber={} policyNumber={} fraudRiskScore={}",
                saved.getClaimNumber(), PiiMaskingUtil.maskPolicyNumber(policy.getPolicyNumber()),
                saved.getFraudRiskScore());
        return toResponse(saved, policy);
    }

    @Transactional
    public ClaimResponse adjudicate(String claimNumber, Decision decision) {
        Claim claim = claimRepository.findByClaimNumber(claimNumber)
                .orElseThrow(ClaimNotFoundException::new);
        if (claim.getStatus() != ClaimStatus.SUBMITTED) {
            throw new BusinessRuleException("Claim has already been adjudicated");
        }
        claim.setStatus(decision == Decision.APPROVE ? ClaimStatus.APPROVED : ClaimStatus.REJECTED);
        Claim saved = claimRepository.save(claim);

        Policy policy = policyRepository.findById(saved.getPolicyId())
                .orElseThrow(PolicyNotFoundException::new);
        log.info("Claim adjudicated claimNumber={} status={}", saved.getClaimNumber(), saved.getStatus());
        return toResponse(saved, policy);
    }

    /** Simple heuristic: 0-70 from claim/coverage ratio, +30 if the policy is under 30 days old. */
    private int calculateFraudRisk(BigDecimal claimAmount, Policy policy) {
        int ratioScore = claimAmount.divide(policy.getCoverageAmount(), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(70)).intValue();
        LocalDate policyStart = LocalDate.ofInstant(policy.getCreatedAt(), ZoneOffset.UTC);
        boolean newPolicy = ChronoUnit.DAYS.between(policyStart, LocalDate.now(ZoneOffset.UTC)) < 30;
        return Math.min(100, ratioScore + (newPolicy ? 30 : 0));
    }

    private ClaimResponse toResponse(Claim claim, Policy policy) {
        return new ClaimResponse(
                claim.getClaimNumber(),
                PiiMaskingUtil.maskPolicyNumber(policy.getPolicyNumber()),
                claim.getClaimAmount(),
                claim.getIncidentDate(),
                claim.getStatus(),
                claim.getFraudRiskScore());
    }
}
