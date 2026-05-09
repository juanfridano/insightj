# InsightJ Local MVP Acceptance Criteria

## 1. Non-negotiable gates

The MVP is not accepted unless every item below is true:

- Runs locally from a clean checkout.
- Uses Spring Boot 3, Java 17, Hibernate 6.
- Detects only `REPEATED_SELECT_N_PLUS_ONE`.
- Implements the loop: Collector -> Evidence JSON -> Doctor/Diagnosis -> Fix Engine -> Validation.
- Emits InsightJ-owned Evidence JSON.
- Emits InsightJ-owned solution report JSON.
- Provides a terminal-readable CLI summary.
- Demonstrates broken and fixed behavior.
- Contains no Sentry product dependency, SDK import, event schema, adapter, or integration path.
- Contains no Juan/company-specific production names in public code, docs, fixtures, reports, or examples.

## 2. Clean checkout acceptance

From repo root, a developer can execute documented commands to:

1. Build the project.
2. Start local dependencies.
3. Run the demo app.
4. Trigger the broken endpoint.
5. Produce evidence and report JSON.
6. Print a CLI summary.
7. Trigger the fixed endpoint or fixed mode.
8. Observe improved query count.

Required command gate:

```bash
./mvnw clean verify
```

Expected result:

- Build succeeds.
- Unit tests pass.
- No Sentry artifacts appear in dependency tree.

## 3. Demo app acceptance

### Required demo domain

- `Customer`
- `Order`
- `OrderItem`
- `Product`

### Required data shape

Seed enough deterministic data to reproduce N+1 reliably:

- Approximately 500 orders.
- Approximately 3,000 order items.
- Approximately 200 products.
- Approximately 100 customers.

Exact counts may vary only if acceptance thresholds still pass.

### Broken endpoint

Endpoint:

```text
GET /orders
```

Acceptance:

- Returns a valid response.
- Produces `>100` total SQL queries.
- Produces `>50` repeated child SELECTs for one normalized SQL pattern.
- Emits one request-scoped evidence file.
- Emits one solution report containing `REPEATED_SELECT_N_PLUS_ONE`.
- Certainty is `likely` or `confirmed` when an application stack frame is available.

Latency target:

- Target `>1500ms` on stable local hardware.
- Query count is the primary gate; latency variance must not block acceptance if query thresholds pass.

### Fixed endpoint

Endpoint or documented mode:

```text
GET /orders-fixed
```

Acceptance:

- Returns equivalent business data for the demo purpose.
- Produces `<10` total SQL queries, or a clearly documented small bounded query count if pagination/fetch strategy requires it.
- Produces `0` N+1 findings.
- Shows at least `80%` latency reduction versus broken endpoint when latency is measured, or reaches target `<150ms` on stable local hardware.

## 4. Collector acceptance

The Collector must capture SQL evidence per request.

Required fields per Evidence JSON file:

- `schemaVersion`.
- `transactionId`.
- `events` ordered by sequence.

Required fields per event:

- `sequence`.
- `sqlNormalized`.
- `sqlRaw`.
- `durationMs`.
- `stackFrames`.

Acceptance:

- One `GET /orders` request creates one evidence JSON file.
- The evidence file is valid JSON.
- The evidence contains all SQL events for the request.
- Events from concurrent requests do not leak into each other.
- Failed requests emit evidence where practical.
- At least one event stack trace contains an application package frame during the demo.
- Collector does not perform diagnosis.
- Collector does not send data over the network.

## 5. Evidence JSON acceptance

Evidence schema acceptance:

- `schemaVersion` equals `1.0` for MVP.
- `transactionId` is non-empty, for example `GET /orders`.
- `events` is present, non-null, and ordered.
- SELECT statements are normalized consistently so repeated N+1 queries group together.
- Raw SQL is preserved where feasible.
- No field names or structures depend on Sentry or any external observability product.

Validation command example:

```bash
jq '.schemaVersion, .transactionId, (.events | length)' demo/target/insightj/latest-evidence.json
```

## 6. Doctor / Diagnosis acceptance

Diagnosis must be pure deterministic Java logic.

Acceptance:

- Runs without Spring context.
- Runs without Hibernate runtime.
- Runs without a database.
- Accepts evidence records or parsed Evidence JSON.
- Groups only within one transaction/request.
- Ignores non-SELECT SQL for MVP finding detection.
- Groups by normalized SELECT SQL.
- Applies a minimum repeated SELECT threshold of `>=20` unless overridden by documented config.
- Emits only `REPEATED_SELECT_N_PLUS_ONE` findings.
- Reports the most credible repeated pattern when multiple patterns exist.
- Does not crash on empty events, invalid-but-parseable reports, or multiple repeated groups.

Required unit tests:

- `detectsRepeatedSelectNPlusOneInSingleTransaction`.
- `doesNotCrossTransactionBoundaries`.
- `ignoresNonSelectStatements`.
- `normalizesSqlLiteralsAndParameters`.
- `requiresMinimumRepeatThreshold`.
- `reportsTotalQueryCountAndRepeatedQueryCount`.
- `selectsMostUsefulUserCodeFrame`.
- `downgradesCertaintyWhenNoUserFrameExists`.
- `doesNotFlagBatchFetchAsConfirmedNPlusOne`.
- `handlesMultipleRepeatedPatternsInOneTransaction`.

## 7. Source mapping acceptance

Acceptance:

- Chooses an application frame when one exists.
- Filters common framework/internal frames before choosing a location.
- Prefers mapper/serializer/service/controller/repository frames in that order.
- Uses `unknown` only when no useful application frame exists.
- Downgrades certainty when source mapping is weak.
- Does not claim exact source precision unless stack evidence supports it.

Certainty rules:

- `confirmed`: repeated SELECT threshold met, useful user-code frame exists, and child lookup pattern is clear.
- `likely`: repeated SELECT threshold met and user-code frame exists, but relationship inference is weaker.
- `possible`: repeated SELECT threshold met but location or relationship inference is weak.

## 8. Fix Engine acceptance

Every N+1 finding must include actionable Spring/JPA recommendations.

Required recommendation names:

- `DTO projection`.
- `@EntityGraph`.
- `JOIN FETCH`.

Each recommendation must include:

- `name`.
- `whenToUse`.
- `example` or implementation sketch.
- Expected impact or tradeoff.

Acceptance:

- Recommendations are specific to the observed repeated SELECT pattern.
- Recommendations explain lazy traversal as the likely cause when evidence supports it.
- Recommendations are understandable without reading source code.
- Recommendations do not imply automatic source code modification.

## 9. Solution report JSON acceptance

Required top-level fields:

- `schemaVersion`.
- `summary`.
- `findings`.
- `validation` when before/after data has been captured.

Required finding fields:

- `type` exactly `REPEATED_SELECT_N_PLUS_ONE`.
- `certainty` one of `confirmed`, `likely`, `possible`.
- `transaction`.
- `location`.
- `evidence.repeatedQueryCount`.
- `evidence.sqlPattern`.
- `evidence.totalQueryCount`.
- `likelyCause`.
- `recommendedFixes`.
- `expectedImpact`.

Acceptance:

- Broken report contains at least one finding.
- Fixed report contains no N+1 finding.
- Report is valid JSON.
- Report includes enough evidence to verify the query-count gate.
- Report does not contain Sentry terminology except in docs that explicitly ban it.
- Report does not contain Juan/company-specific names.

## 10. Validation acceptance

Validation must compare broken and fixed behavior.

Broken gate:

- Total query count `>100`.
- Repeated SELECT count `>50`.
- Finding type `REPEATED_SELECT_N_PLUS_ONE`.

Fixed gate:

- Total query count `<10`.
- Repeated SELECT count `0`.
- Finding count `0`.

Latency gate:

- Use latency as supporting evidence.
- Accept fixed latency `<150ms` where stable.
- Otherwise accept `>=80%` improvement from broken to fixed.

Required validation output:

- Before transaction.
- Before total query count.
- Before repeated query count.
- After transaction.
- After total query count.
- After repeated query count.
- Finding disappeared: true/false.

## 11. CLI acceptance

CLI command:

```bash
java -jar insightj-cli/target/insightj-cli.jar demo/target/insightj/latest-report.json
```

Acceptance:

- Reads solution report JSON.
- Prints human-readable terminal output.
- Shows finding type, transaction, certainty, location, query counts, SQL pattern, likely cause, fixes, and validation result.
- Exits successfully for valid report files.
- Provides clean user-facing errors for:
  - missing file,
  - invalid JSON,
  - unsupported schema version,
  - no findings.
- Does not print Java stack traces for normal user mistakes.
- Optional CI mode may exit non-zero when findings are present.

## 12. No-Sentry acceptance

Required checks before claiming MVP completion:

```bash
./mvnw -q dependency:tree | grep -i sentry && exit 1 || true
! grep -RIn --exclude-dir=.git --exclude='PRODUCT_SPEC.md' --exclude='ACCEPTANCE_CRITERIA.md' --exclude='MVP.md' --exclude='mvp-backlog.md' --exclude='qa-mvp-gates.md' 'io\.sentry\|sentry' .
```

Acceptance:

- No implementation dependency on Sentry.
- No source import from Sentry.
- No schema imported from Sentry.
- No collector adapter framed around Sentry events.
- Docs may mention Sentry only as a prohibited dependency/path.

## 13. Public naming acceptance

Acceptance:

- Demo uses only neutral ecommerce names.
- Reports use only neutral ecommerce names.
- Fixtures use only neutral ecommerce names.
- No company/customer/internal production names appear.
- No private Juan-specific context appears in public project docs, examples, or reports.

Suggested check:

```bash
grep -RIn --exclude-dir=.git 'Juan\|company-specific\|production-name-placeholder' . && exit 1 || true
```

The exact private-name denylist should be maintained locally if real names are discovered; do not publish it.

## 14. Release blockers

Block MVP release if any are true:

- Clean checkout build fails.
- Demo cannot reproduce N+1.
- Broken endpoint query count is `<=100`.
- Repeated SELECT count is `<=50` for the demo finding.
- Fixed endpoint does not reduce query count below the gate.
- Evidence JSON is missing or invalid.
- Evidence from concurrent requests leaks across transactions.
- Diagnosis requires Spring/database runtime.
- Synthetic confirmed N+1 test fails.
- Multi-transaction isolation test fails.
- Batch fetch or pagination fixture is classified as `confirmed` N+1.
- Report lacks actionable fix recommendations.
- Report overclaims source location.
- CLI output is not understandable without docs.
- Any Sentry dependency/import/integration path appears.
- Public examples contain Juan/company-specific production names.
- Scope expands beyond `REPEATED_SELECT_N_PLUS_ONE` before the local MVP works.
