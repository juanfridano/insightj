# InsightJ MVP QA Gates

This document defines the Day 1-7 verification gates for the InsightJ MVP.

## Non-negotiable MVP boundaries

- Java 17+
- Spring Boot 3.x
- Hibernate 6.x
- InsightJ-owned runtime collector
- One finding only: `REPEATED_SELECT_N_PLUS_ONE`
- Product loop: Collector -> Evidence JSON -> Diagnosis -> Fix Recommendation -> Validation
- No Sentry dependency, import, adapter, JSON import, integration, or product framing
- No Juan/company-specific production names in public fixtures, examples, reports, or commits

## Day 1 gate — broken demo app

Goal: a neutral ecommerce demo reliably reproduces N+1.

Required fixture:

- Domain: `Order`, `OrderItem`, `Product`, `Customer`
- Endpoint: `GET /orders`
- Postgres via Docker
- Deterministic seed data:
  - ~500 orders
  - ~3,000 order items
  - ~200 products
  - ~100 customers

Acceptance:

- Clean checkout can start demo with one documented command.
- `GET /orders` produces:
  - `>100` total SQL queries
  - `>50` repeated child `SELECT`s for one normalized SQL pattern
  - target latency `>1500ms` where the environment is stable
- Query-count gate is primary; latency is secondary because machine/container speed varies.

Suggested acceptance commands:

```bash
# from repo root
./mvnw -q -pl demo spring-boot:run

# separate terminal
curl -sS http://localhost:8080/orders >/tmp/insightj-orders.json

# expected once instrumentation exists
jq '.summary.totalQueryCount, .findings[0].evidence.repeatedQueryCount' demo/target/insightj/*.json
```

## Day 2 gate — evidence capture

Goal: InsightJ owns runtime evidence capture before packaging as a starter.

Collector requirements:

- Wire `datasource-proxy` manually in demo first.
- Capture every query with:
  - transaction/request name
  - normalized SQL
  - raw SQL
  - duration in ms
  - timestamp or sequence number
  - thread/request correlation id
  - stack frames
- Emit evidence at request end.
- Failed request should still emit evidence where practical.
- Concurrent requests must not leak SQL events into each other.

Acceptance:

- One `GET /orders` creates one request-scoped evidence JSON file.
- Evidence contains all SQL events for that request.
- At least one stack trace includes an application package frame.
- No Spring/Sentry assumptions in evidence schema.

## Day 3 gate — diagnosis layer

Goal: pure deterministic N+1 diagnosis.

Architecture requirement:

- Diagnosis code must not require Spring context.
- Diagnosis input is normalized evidence events.
- Diagnosis output is diagnostic findings consumed by report generation.

Acceptance:

- Synthetic confirmed N+1 stream produces one `REPEATED_SELECT_N_PLUS_ONE` finding.
- Real demo evidence produces one finding for `GET /orders`.
- Events from different transactions are never grouped together.
- Non-SELECT statements are ignored for this MVP finding.
- Repeat threshold is enforced.

Recommended threshold:

- Report when repeated `SELECT` count is `>=20`.
- `>=50` plus useful user-code frame can be `likely` or `confirmed`.

## Day 4 gate — source mapping spike

Goal: report points to a developer-recognizable place without overclaiming.

Useful source frame priority:

1. DTO mapper
2. Domain getter adjacent to serialization
3. Service method
4. Controller method
5. Repository method

Avoid choosing framework/internal frames when an app frame exists:

- Hibernate
- Spring framework
- datasource-proxy
- servlet container
- Jackson internals

Certainty rules:

- `confirmed`: threshold met, useful user-code frame, mapper/serialization/service traversal context, child lookup by parent FK pattern.
- `likely`: threshold met, user-code frame, weaker relationship inference.
- `possible`: threshold met, weak/no user-code frame or weak relationship inference.

Acceptance:

- Report location is recognizable to a developer.
- If source mapping is weak, certainty is downgraded.
- Tool must not claim exact source line when the stack does not justify it.

## Day 5 gate — fix recommendation and validation

Goal: report moves from symptom to solution and proves improvement.

Required recommendations:

- DTO projection
- `@EntityGraph` or `JOIN FETCH`

Report must include:

- likely cause
- ranked fix options
- example/snippet or implementation sketch
- expected impact
- certainty

Validation acceptance:

- Apply at least one fix in the demo.
- Fixed endpoint or mode produces:
  - `<10` total SQL queries
  - no `REPEATED_SELECT_N_PLUS_ONE` finding
  - target latency `<150ms` where stable, or at least `80%` latency reduction versus broken endpoint

Suggested before/after commands:

```bash
# Broken
curl -sS http://localhost:8080/orders >/tmp/orders-broken.json
jq '.summary.totalQueryCount, .findings[0].evidence.repeatedQueryCount' demo/target/insightj/latest-report.json

# Fixed
curl -sS http://localhost:8080/orders-fixed >/tmp/orders-fixed.json
jq '.summary.totalQueryCount, (.findings | length)' demo/target/insightj/latest-report.json
```

## Day 6 gate — starter packaging

Goal: one dependency/config path enables InsightJ in the demo.

Expected modules:

- `insightj-core`
- `insightj-spring-boot-starter`
- `demo`

Acceptance:

- Demo no longer needs hand-wired collector code.
- Adding the starter dependency enables the collection/diagnosis/report pipeline.
- Evidence/report schema remains stable.
- Clean build passes from repo root.

Suggested commands:

```bash
./mvnw clean verify
./mvnw -q -pl demo spring-boot:run
curl -sS http://localhost:8080/orders >/tmp/orders.json
ls -la demo/target/insightj/
```

## Day 7 gate — CLI summary

Goal: developer can understand the issue and fix without opening docs.

CLI must print:

- finding type
- transaction
- certainty
- likely source location
- repeated query count
- total query count
- SQL pattern
- likely cause
- recommended fixes
- expected impact

CLI must fail cleanly for:

- missing file
- invalid JSON
- unsupported schema version
- no findings

Suggested command:

```bash
./mvnw -q -pl insightj-cli package
java -jar insightj-cli/target/insightj-cli.jar demo/target/insightj/latest-report.json
```

Acceptance:

- CLI output is readable in terminal.
- No Java stack dump for normal user mistakes.
- No Sentry terminology appears in output.

## Synthetic fixture list

Create synthetic fixtures as Java builders and/or JSON snapshots.

1. `confirmed-n-plus-one`
   - same transaction
   - one parent query
   - 100 repeated child SELECTs
   - same normalized SQL
   - stack points to mapper/serializer

2. `likely-n-plus-one`
   - 20-50 repeated child SELECTs
   - user-code frame visible
   - parent query/relationship inference weaker

3. `possible-n-plus-one`
   - threshold met
   - weak source mapping

4. `pagination-not-n-plus-one`
   - repeated-looking page queries
   - must not be confirmed

5. `polling-or-retry-not-n-plus-one`
   - same query repeated over time
   - no lazy traversal stack
   - should not trigger or should be low-certainty only

6. `legitimate-lookup-not-confirmed`
   - repeated small reference/config lookup
   - should not be confirmed

7. `multi-transaction-isolation`
   - same SQL repeated across several requests
   - must not aggregate into one finding

8. `framework-noise`
   - auth, health check, schema, and app SQL mixed
   - diagnosis isolates endpoint transaction

9. `batch-fetch-not-confirmed`
   - `IN (?, ?, ?)` batch pattern
   - should not be classified as classic confirmed N+1

10. `multiple-repeated-patterns`
   - two repeated SELECT patterns in one transaction
   - MVP may report top one, but must not crash

## Required diagnosis unit tests

- `detectsRepeatedSelectNPlusOneInSingleTransaction`
- `doesNotCrossTransactionBoundaries`
- `ignoresNonSelectStatements`
- `normalizesSqlLiteralsAndParameters`
- `requiresMinimumRepeatThreshold`
- `reportsTotalQueryCountAndRepeatedQueryCount`
- `selectsMostUsefulUserCodeFrame`
- `downgradesCertaintyWhenNoUserFrameExists`
- `doesNotFlagBatchFetchAsConfirmedNPlusOne`
- `handlesMultipleRepeatedPatternsInOneTransaction`

## Evidence JSON expectations

Minimum evidence event shape:

```json
{
  "schemaVersion": "1.0",
  "transactionId": "GET /orders",
  "events": [
    {
      "sequence": 1,
      "sqlNormalized": "select ... from order_items where order_id = ?",
      "sqlRaw": "select ...",
      "durationMs": 3.4,
      "stackFrames": [
        "com.example.OrderMapper.toDto(OrderMapper.java:42)"
      ]
    }
  ]
}
```

Schema gates:

- `schemaVersion` required.
- `transactionId` required.
- `events` required and ordered.
- Each event requires `sqlNormalized`, `sqlRaw`, `durationMs`, and `stackFrames`.
- Raw evidence must not use Sentry schema names.

## Solution report JSON expectations

Minimum solution report shape:

```json
{
  "schemaVersion": "1.0",
  "findings": [
    {
      "type": "REPEATED_SELECT_N_PLUS_ONE",
      "certainty": "confirmed",
      "transaction": "GET /orders",
      "location": "com.example.OrderMapper.toDto(OrderMapper.java:42)",
      "evidence": {
        "repeatedQueryCount": 149,
        "sqlPattern": "select ... from order_items where order_id = ?",
        "totalQueryCount": 174,
        "durationMs": 1530
      },
      "likelyCause": "A lazy collection is accessed once per parent entity during response mapping or serialization.",
      "recommendedFixes": [
        {
          "name": "DTO projection",
          "whenToUse": "Best when the endpoint only needs read-only response data.",
          "example": "..."
        },
        {
          "name": "@EntityGraph or JOIN FETCH",
          "whenToUse": "Best when loading an aggregate intentionally.",
          "example": "..."
        }
      ],
      "expectedImpact": "Reduce repeated child queries to 1-2 deliberate queries."
    }
  ]
}
```

Schema gates:

- `type` must equal `REPEATED_SELECT_N_PLUS_ONE`.
- `certainty` must be one of `confirmed`, `likely`, `possible`.
- `transaction` required.
- `location` required; may be `unknown` only for `possible`.
- `evidence.repeatedQueryCount` required and positive.
- `evidence.sqlPattern` required.
- `recommendedFixes` must include DTO projection and `@EntityGraph` or `JOIN FETCH`.
- Report must not contain Sentry terminology.
- Report must not contain Juan/company-specific names.

## No-Sentry checks

Run these before any MVP claim:

```bash
# dependency tree should contain no Sentry artifacts
./mvnw -q dependency:tree | grep -i sentry && exit 1 || true

# source and docs should contain no Sentry imports/integration paths
! grep -RIn --exclude-dir=.git --exclude='qa-mvp-gates.md' 'io\.sentry\|sentry' .
```

Notes:

- The QA docs may mention Sentry only as a banned dependency/integration.
- Implementation, demo fixtures, report schema, CLI output, and README should not frame Sentry as an input path.

## Demo before/after acceptance summary

Before fix:

```bash
curl -sS http://localhost:8080/orders >/tmp/orders-broken.json
java -jar insightj-cli/target/insightj-cli.jar demo/target/insightj/latest-report.json
```

Expected:

- `REPEATED_SELECT_N_PLUS_ONE` shown.
- certainty `likely` or `confirmed`.
- total query count `>100`.
- repeated SELECT count `>50`.
- location is recognizable.
- DTO projection and `@EntityGraph`/`JOIN FETCH` fixes are listed.

After fix:

```bash
curl -sS http://localhost:8080/orders-fixed >/tmp/orders-fixed.json
java -jar insightj-cli/target/insightj-cli.jar demo/target/insightj/latest-report.json
```

Expected:

- total query count `<10`.
- no N+1 finding.
- latency `<150ms` where stable, or `>=80%` reduction from broken endpoint.

## Release blockers

Block MVP release if any are true:

- Broken demo cannot reproduce N+1.
- Fixed demo does not reduce query count.
- Collector cannot emit request-scoped evidence JSON.
- Concurrent requests leak evidence.
- Stack traces are missing/unusable.
- Synthetic confirmed N+1 test fails.
- Multi-transaction isolation fails.
- Pagination/batch fixture becomes `confirmed`.
- Report claims exact line without valid user-code frame.
- Report lacks actionable fix recommendations.
- CLI is not understandable without docs.
- Any Sentry dependency/import/integration appears.
- Public examples contain Juan/company-specific names.
- Scope expands beyond `REPEATED_SELECT_N_PLUS_ONE`.
- Clean checkout build/test fails.
