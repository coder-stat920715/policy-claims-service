package com.enterprise.insurance.service;

import com.enterprise.insurance.domain.Policy;
import com.enterprise.insurance.domain.PolicyStatus;
import com.enterprise.insurance.dto.PolicyRequest;
import com.enterprise.insurance.dto.PolicyResponse;
import com.enterprise.insurance.exception.PolicyNotFoundException;
import com.enterprise.insurance.repository.PolicyRepository;
import com.enterprise.insurance.util.PiiMaskingUtil;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PolicyService {

    private static final Logger log = LoggerFactory.getLogger(PolicyService.class);

    private final PolicyRepository policyRepository;

    public PolicyService(PolicyRepository policyRepository) {
        this.policyRepository = policyRepository;
    }

    @Transactional
    public PolicyResponse issue(PolicyRequest request) {
        Policy policy = new Policy();
        policy.setPolicyNumber("POL-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase());
        policy.setHolderName(request.holderName());
        policy.setSsnLastFour(request.ssnLastFour());
        policy.setPolicyType(request.policyType());
        policy.setCoverageAmount(request.coverageAmount());
        policy.setStatus(PolicyStatus.ACTIVE);

        Policy saved = policyRepository.save(policy);
        log.info("Policy issued policyNumber={} type={}",
                PiiMaskingUtil.maskPolicyNumber(saved.getPolicyNumber()), saved.getPolicyType());
        return PolicyResponse.issued(saved);
    }

    @Transactional(readOnly = true)
    public PolicyResponse get(String policyNumber) {
        Policy policy = policyRepository.findByPolicyNumber(policyNumber)
                .orElseThrow(PolicyNotFoundException::new);
        return PolicyResponse.masked(policy);
    }
}
