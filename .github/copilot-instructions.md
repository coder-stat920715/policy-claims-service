# Copilot Instructions — policy-claims-service

Java 21 / Spring Boot 3.3 / Maven insurance microservice in a regulated environment. Build & verify with `./mvnw clean test`.

## Architecture & Java 21
- Layers: `controller` → `service` → `repository`; DTOs are `record`s; entities never returned from controllers.
- **Constructor injection only**. No field `@Autowired`, no Lombok. Entities must not define `toString()`.

## Security
- Spring Security with `@EnableMethodSecurity`. Roles: `ROLE_ADJUSTER`, `ROLE_UNDERWRITER`, `ROLE_ADMIN`.
- **Every POST/PUT/PATCH/DELETE endpoint must have `@PreAuthorize`** using the narrowest role; claim adjudication is ADMIN only.
- No hard-coded secrets; never widen `permitAll()` beyond health/info and OpenAPI docs.

## PII / PHI (zero tolerance)
- `policyNumber`, `ssn`/`ssnLastFour`, `holderName` must never appear unmasked in logs, exception messages, or API responses.
- Always use `PiiMaskingUtil.maskPolicyNumber / maskSsn / maskName`. Never log entities or request DTOs wholesale.

## Error handling
- Throw domain exceptions with static, PII-free messages. `GlobalExceptionHandler` returns RFC 7807 `ProblemDetail`
  with no stack traces and no echoed rejected values.

## Validation & testing
- Validate request records with Jakarta Bean Validation (`@NotBlank`, `@Positive`, `@Pattern`, `@PastOrPresent`).
- Every service method needs JUnit 5 tests (positive + negative). Controllers need MockMvc tests for 400/401/403.
