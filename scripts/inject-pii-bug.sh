#!/usr/bin/env bash
# Injects a deliberate PII-logging violation for demoing the compliance agents.
set -euo pipefail
F=src/main/java/com/enterprise/insurance/service/LegacyClaimAuditLogger.java
cat > "$F" <<'JAVA'
package com.enterprise.insurance.service;

import com.enterprise.insurance.domain.Policy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LegacyClaimAuditLogger {

    private static final Logger log = LoggerFactory.getLogger(LegacyClaimAuditLogger.class);

    public void logSubmission(Policy policy, String claimNumber) {
        log.info("Claim " + claimNumber + " submitted for holder=" + policy.getHolderName()
                + " ssn=" + policy.getSsnLastFour() + " policy=" + policy.getPolicyNumber());
    }
}
JAVA
git add -N "$F" 2>/dev/null || true
echo "Injected: $F  (remove with: rm $F)"
