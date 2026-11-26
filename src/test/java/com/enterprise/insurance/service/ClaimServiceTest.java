package com.enterprise.insurance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.enterprise.insurance.domain.Claim;
import com.enterprise.insurance.domain.ClaimStatus;
import com.enterprise.insurance.domain.Decision;
import com.enterprise.insurance.domain.Policy;
import com.enterprise.insurance.domain.PolicyStatus;
import com.enterprise.insurance.domain.PolicyType;
import com.enterprise.insurance.dto.ClaimRequest;
import com.enterprise.insurance.dto.ClaimResponse;
import com.enterprise.insurance.exception.BusinessRuleException;
import com.enterprise.insurance.exception.ClaimNotFoundException;
import com.enterprise.insurance.exception.PolicyNotFoundException;
import com.enterprise.insurance.repository.ClaimRepository;
import com.enterprise.insurance.repository.PolicyRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;

@ExtendWith(MockitoExtension.class)
class ClaimServiceTest {

    private static final String POLICY_NUMBER = "POL-ABCD1234";

    @Mock
    private ClaimRepository claimRepository;
    @Mock
    private PolicyRepository policyRepository;
    @InjectMocks
    private ClaimService claimService;

    private Policy policy(PolicyStatus status, String coverage) {
        Policy p = new Policy();
        p.setId(1L);
        p.setPolicyNumber(POLICY_NUMBER);
        p.setHolderName("Jane Doe");
        p.setSsnLastFour("6789");
        p.setPolicyType(PolicyType.AUTO);
        p.setCoverageAmount(new BigDecimal(coverage));
        p.setStatus(status);
        p.setCreatedAt(Instant.now().minus(400, ChronoUnit.DAYS));
        return p;
    }

    private ClaimRequest request(String amount) {
        return new ClaimRequest(POLICY_NUMBER, new BigDecimal(amount), LocalDate.now().minusDays(3), "Water damage");
    }

    private Claim submittedClaim() {
        Claim c = new Claim();
        c.setId(10L);
        c.setClaimNumber("CLM-ABCD1234");
        c.setPolicyId(1L);
        c.setClaimAmount(new BigDecimal("5000.00"));
        c.setIncidentDate(LocalDate.now().minusDays(3));
        c.setDescription("Water damage");
        c.setStatus(ClaimStatus.SUBMITTED);
        return c;
    }

    @Test
    void submit_succeeds_whenPolicyActiveAndWithinCoverage() {
        when(policyRepository.findByPolicyNumber(POLICY_NUMBER))
                .thenReturn(Optional.of(policy(PolicyStatus.ACTIVE, "100000.00")));
        when(claimRepository.save(any(Claim.class))).thenAnswer(inv -> inv.getArgument(0));

        ClaimResponse response = claimService.submit(request("5000.00"));

        assertThat(response.status()).isEqualTo(ClaimStatus.SUBMITTED);
        assertThat(response.claimNumber()).startsWith("CLM-");
        assertThat(response.fraudRiskScore()).isBetween(0, 100);
        verify(claimRepository).save(any(Claim.class));
    }

    @Test
    void submit_rejected_whenPolicyInactive() {
        when(policyRepository.findByPolicyNumber(POLICY_NUMBER))
                .thenReturn(Optional.of(policy(PolicyStatus.LAPSED, "100000.00")));

        assertThatThrownBy(() -> claimService.submit(request("5000.00")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Policy is not active");
        verify(claimRepository, never()).save(any(Claim.class));
    }

    @Test
    void submit_rejected_whenCoverageLimitExceeded() {
        when(policyRepository.findByPolicyNumber(POLICY_NUMBER))
                .thenReturn(Optional.of(policy(PolicyStatus.ACTIVE, "10000.00")));

        assertThatThrownBy(() -> claimService.submit(request("10000.01")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Claim amount exceeds policy coverage limit");
        verify(claimRepository, never()).save(any(Claim.class));
    }

    @Test
    void submit_throwsNotFound_whenPolicyMissing() {
        when(policyRepository.findByPolicyNumber(POLICY_NUMBER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> claimService.submit(request("100.00")))
                .isInstanceOf(PolicyNotFoundException.class);
    }

    @Test
    void submit_masksPiiInResponseAndLogs() {
        Logger logger = (Logger) LoggerFactory.getLogger(ClaimService.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            when(policyRepository.findByPolicyNumber(POLICY_NUMBER))
                    .thenReturn(Optional.of(policy(PolicyStatus.ACTIVE, "100000.00")));
            when(claimRepository.save(any(Claim.class))).thenAnswer(inv -> inv.getArgument(0));

            ClaimResponse response = claimService.submit(request("5000.00"));

            assertThat(response.policyNumber()).doesNotContain("POL-ABCD").endsWith("1234");
            assertThat(appender.list).isNotEmpty();
            assertThat(appender.list).allSatisfy(event -> assertThat(event.getFormattedMessage())
                    .doesNotContain(POLICY_NUMBER)
                    .doesNotContain("Jane")
                    .doesNotContain("6789"));
        } finally {
            logger.detachAppender(appender);
        }
    }

    @Test
    void adjudicate_approvesSubmittedClaim() {
        when(claimRepository.findByClaimNumber("CLM-ABCD1234")).thenReturn(Optional.of(submittedClaim()));
        when(claimRepository.save(any(Claim.class))).thenAnswer(inv -> inv.getArgument(0));
        when(policyRepository.findById(1L)).thenReturn(Optional.of(policy(PolicyStatus.ACTIVE, "100000.00")));

        ClaimResponse response = claimService.adjudicate("CLM-ABCD1234", Decision.APPROVE);

        assertThat(response.status()).isEqualTo(ClaimStatus.APPROVED);
    }

    @Test
    void adjudicate_rejectsSubmittedClaim() {
        when(claimRepository.findByClaimNumber("CLM-ABCD1234")).thenReturn(Optional.of(submittedClaim()));
        when(claimRepository.save(any(Claim.class))).thenAnswer(inv -> inv.getArgument(0));
        when(policyRepository.findById(1L)).thenReturn(Optional.of(policy(PolicyStatus.ACTIVE, "100000.00")));

        ClaimResponse response = claimService.adjudicate("CLM-ABCD1234", Decision.REJECT);

        assertThat(response.status()).isEqualTo(ClaimStatus.REJECTED);
    }

    @Test
    void adjudicate_fails_whenAlreadyAdjudicated() {
        Claim claim = submittedClaim();
        claim.setStatus(ClaimStatus.APPROVED);
        when(claimRepository.findByClaimNumber("CLM-ABCD1234")).thenReturn(Optional.of(claim));

        assertThatThrownBy(() -> claimService.adjudicate("CLM-ABCD1234", Decision.REJECT))
                .isInstanceOf(BusinessRuleException.class);
        verify(claimRepository, never()).save(any(Claim.class));
    }

    @Test
    void adjudicate_throwsNotFound_whenClaimMissing() {
        when(claimRepository.findByClaimNumber("CLM-MISSING1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> claimService.adjudicate("CLM-MISSING1", Decision.APPROVE))
                .isInstanceOf(ClaimNotFoundException.class);
    }
}
