# Testing Guide

## 1. Prerequisites
- JDK 21 (`java -version`), Postman (or `npx newman`), git.
- One-time wrapper: `mvn -N wrapper:wrapper -Dmaven=3.9.9`

## 2. Automated tests
    ./mvnw clean test
Expected: all tests in `ClaimServiceTest`, `PolicyServiceTest`, `PiiMaskingUtilTest`, `ClaimControllerTest` pass (BUILD SUCCESS).

## 3. Start the app
    ./mvnw spring-boot:run
Wait for "Started PolicyClaimsApplication". Verify: `curl http://localhost:8080/actuator/health` -> `{"status":"UP"}`.
Restarting wipes data (in-memory H2); rerun the collection from the top after a restart.

## 4. Postman
1. Postman -> Import -> select both files in `postman/`:
   `policy-claims-service.postman_collection.json` and `local.postman_environment.json`.
2. Top-right environment dropdown -> choose **Local**. If you set `DEMO_PASSWORD`, update the `password` variable.
3. Open the collection -> **Run** -> keep order -> **Run Policy & Claims Service**.
   (Do not shuffle: requests chain via `policyNumber` and `claimNumber`, set by test scripts.)
4. Every request has assertions in its Tests tab; all should be green.

### Expected results
| # | Request | User | Expect |
|---|---------|------|--------|
| 0 | Health, OpenAPI | none | 200 |
| 1 | Issue policy | underwriter | 201, ACTIVE, name `J*** D***`, SSN `***-**-6789`, saves policyNumber |
| 2 | Issue policy invalid | underwriter | 400, `errors` for holderName/ssnLastFour/coverageAmount |
| 3 | Issue policy | adjuster | 403 |
| 4 | Issue policy | none | 401 |
| 5 | Get policy | adjuster | 200, policyNumber like `********1234`, name/SSN masked |
| 6 | Get unknown policy | adjuster | 404 "Policy not found" |
| 7 | Submit claim | adjuster | 201, SUBMITTED, fraudRiskScore 0-100 (new policy => +30), saves claimNumber |
| 8 | Submit invalid claim | adjuster | 400, bad values NOT echoed |
| 9 | Claim over coverage | adjuster | 422 "exceeds policy coverage limit" |
| 10 | Claim unknown policy | adjuster | 404 |
| 11 | Claim unauthenticated | none | 401 |
| 12 | Adjudicate | adjuster | 403 |
| 13 | Adjudicate | underwriter | 403 |
| 14 | Adjudicate bad decision | admin | 400 |
| 15 | Adjudicate APPROVE | admin | 200, APPROVED |
| 16 | Adjudicate again | admin | 422 "already been adjudicated" |
| 17 | Adjudicate unknown | admin | 404 |

## 5. CLI alternative (Newman)
    npx newman run postman/policy-claims-service.postman_collection.json -e postman/local.postman_environment.json

## 6. Manual curl spot checks
    curl -u underwriter:change-me-local-only -H 'Content-Type: application/json' \
      -d '{"holderName":"Jane Doe","ssnLastFour":"6789","policyType":"AUTO","coverageAmount":50000}' \
      http://localhost:8080/api/v1/policies
    curl -u adjuster:change-me-local-only http://localhost:8080/api/v1/policies/<POLICY_NUMBER>

## 7. Verify PII is not in logs
After running the collection, search the console output: `Jane`, `6789` and full `POL-XXXXXXXX` numbers must not appear
(you should see only masked numbers like `********1234`).

## 8. Agent demo
Follow README "Live demo": `./scripts/inject-pii-bug.sh`, then run the Claude Code subagent and the Copilot agent;
both must report FAIL / CRITICAL for `LegacyClaimAuditLogger.java`. Remove it with `rm` afterwards (and don't run Postman
with that file present if you want a clean log check, since it's unused code but still compiles).
