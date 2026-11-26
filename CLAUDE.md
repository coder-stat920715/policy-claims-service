# policy-claims-service — Claude Code Project Context

Insurance Policy & Claims microservice (Java 21, Spring Boot 3.3, Maven, H2 for local).
Regulated environment: treat every change as audit-relevant.

## Architecture (package `com.enterprise.insurance`)
`controller` (HTTP only) → `service` (business rules, `@Transactional`) → `repository` (Spring Data JPA)
plus `domain` (entities/enums), `dto` (records + Jakarta validation), `security`, `exception`, `util`.
Controllers never touch repositories. Entities never leave the service layer; return DTO records.

## Java 21 conventions
- DTOs are `record`s. Use `var` only when the type is obvious. Prefer `Optional.orElseThrow(...)` over null checks.
- **Constructor injection only** — no field `@Autowired`, no setter injection, no Lombok.
- Entities have **no `toString()`** (prevents accidental PII logging).
- Errors: throw domain exceptions; `GlobalExceptionHandler` maps them to RFC 7807 `ProblemDetail`.
  Exception messages are static strings — never include identifiers or PII.

## Verification commands
- Full verify: `./mvnw clean test`
- Fast compile check: `./mvnw test-compile -q` (also runs automatically after Edit/Write via hook)
- Run app: `./mvnw spring-boot:run`

## Non-negotiable compliance rules
1. **Zero unmasked PII/PHI in logs or responses**: `policyNumber`, `ssn`/`ssnLastFour`, `holderName`.
   Always pass through `PiiMaskingUtil` (`maskPolicyNumber`, `maskSsn`, `maskName`) before logging or returning.
   Never log entities or request DTOs wholesale. Never log exception messages/stack traces that may embed PII.
2. **Every state-mutating endpoint (POST/PUT/PATCH/DELETE) needs `@PreAuthorize`** with the narrowest role.
   Roles: `ROLE_ADJUSTER`, `ROLE_UNDERWRITER`, `ROLE_ADMIN`. Adjudication is ADMIN only.
3. **Every public service method needs JUnit 5 tests** — at least one positive and one negative path.
4. Validate all inbound payloads with Jakarta Bean Validation; error responses must not echo rejected values.
5. No secrets in code or config; use env vars. Demo credentials are local-only.

## Agents
- `insurance-compliance-auditor` — read-only audit of diffs/packages. Use before every PR.
- `claims-feature-developer` — scoped feature implementation following the rules above.
