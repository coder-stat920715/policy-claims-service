package com.enterprise.insurance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.enterprise.insurance.domain.Policy;
import com.enterprise.insurance.domain.PolicyStatus;
import com.enterprise.insurance.domain.PolicyType;
import com.enterprise.insurance.dto.PolicyRequest;
import com.enterprise.insurance.dto.PolicyResponse;
import com.enterprise.insurance.exception.PolicyNotFoundException;
import com.enterprise.insurance.repository.PolicyRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PolicyServiceTest {

    @Mock
    private PolicyRepository policyRepository;
    @InjectMocks
    private PolicyService policyService;

    @Test
    void issue_createsActivePolicyWithMaskedPii() {
        when(policyRepository.save(any(Policy.class))).thenAnswer(inv -> {
            Policy p = inv.getArgument(0);
            p.setCreatedAt(Instant.now());
            return p;
        });

        PolicyResponse response = policyService.issue(
                new PolicyRequest("Jane Doe", "6789", PolicyType.LIFE, new BigDecimal("250000")));

        assertThat(response.status()).isEqualTo(PolicyStatus.ACTIVE);
        assertThat(response.policyNumber()).matches("^POL-[A-Z0-9]{8}$");
        assertThat(response.holderName()).isEqualTo("J*** D***");
        assertThat(response.ssnLastFour()).isEqualTo("***-**-6789");
    }

    @Test
    void get_returnsMaskedPolicy() {
        Policy p = new Policy();
        p.setPolicyNumber("POL-ABCD1234");
        p.setHolderName("Jane Doe");
        p.setSsnLastFour("6789");
        p.setPolicyType(PolicyType.HOME);
        p.setCoverageAmount(new BigDecimal("1000"));
        p.setStatus(PolicyStatus.ACTIVE);
        p.setCreatedAt(Instant.now());
        when(policyRepository.findByPolicyNumber("POL-ABCD1234")).thenReturn(Optional.of(p));

        PolicyResponse response = policyService.get("POL-ABCD1234");

        assertThat(response.policyNumber()).isEqualTo("********1234");
        assertThat(response.holderName()).doesNotContain("Jane", "Doe");
    }

    @Test
    void get_throwsNotFound_whenMissing() {
        when(policyRepository.findByPolicyNumber("POL-MISSING1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> policyService.get("POL-MISSING1")).isInstanceOf(PolicyNotFoundException.class);
    }
}
