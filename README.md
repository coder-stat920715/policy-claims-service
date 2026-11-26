# policy-claims-service

## One-time setup (Maven wrapper)
Requires JDK 21 and a one-time local Maven install to generate the wrapper:
    mvn -N wrapper:wrapper -Dmaven=3.9.9
    git init && git add -A && git commit -m "init"

## Build, test, run
    ./mvnw clean test
    ./mvnw spring-boot:run
Swagger UI: http://localhost:8080/swagger-ui.html
Demo users (password from DEMO_PASSWORD, default `change-me-local-only`): adjuster, underwriter, admin

    curl -u underwriter:change-me-local-only -H 'Content-Type: application/json' \
      -d '{"holderName":"Jane Doe","ssnLastFour":"6789","policyType":"AUTO","coverageAmount":50000}' \
      http://localhost:8080/api/v1/policies

## Live demo: agents catch a PII-logging bug
    ./scripts/inject-pii-bug.sh

Claude Code (interactive):
    claude
    > Use the insurance-compliance-auditor subagent to audit my current git diff

Claude Code (headless):
    claude -p "Use the insurance-compliance-auditor subagent to audit src/main/java/com/enterprise/insurance/service for PII leakage"

GitHub Copilot (VS Code): open Chat → agent picker → `enterprise-pr-reviewer`, then:
    Review the uncommitted changes and produce the PR scorecard.
GitHub Copilot CLI:
    copilot --agent enterprise-pr-reviewer --prompt "Review the uncommitted changes and produce the PR scorecard"

Expected: FAIL verdict, CRITICAL finding at LegacyClaimAuditLogger.java (holder name, SSN, policy number logged unmasked)
with a fix using PiiMaskingUtil. Clean up: `rm src/main/java/com/enterprise/insurance/service/LegacyClaimAuditLogger.java`
