# InsightJ Local MVP Product Spec

## 1. Product promise

InsightJ is a local-first runtime diagnostics tool for Java developers. The MVP proves one narrow loop:

```text
Collector -> Evidence JSON -> Doctor/Diagnosis -> Fix Engine -> Validation
```

For a Spring Boot 3 / Java 17 / Hibernate 6 application, InsightJ detects one problem type: repeated SELECT N+1 behavior. It then writes owned evidence and solution reports that explain what happened, where it likely happened, and how to fix it.

The MVP must show a working local demo, not only plans or static documentation.

## 2. Hard constraints

### In scope

- Java 17.
- Spring Boot 3.x.
- Hibernate 6.x.
- Local Maven multi-module repo.
- Local Postgres-backed demo app.
- Runtime SQL evidence collection.
- InsightJ-owned Evidence JSON schema.
- Pure Java diagnosis layer.
- One finding type: `REPEATED_SELECT_N_PLUS_ONE`.
- Fix recommendations for Spring Data JPA/Hibernate usage.
- Before/after validation using query count as the primary metric.
- CLI or terminal-readable summary from JSON report.

### Out of scope

- Sentry product dependency, SDK, import path, event schema, adapter, or integration framing.
- SaaS service.
- IDE plugin.
- Java agent.
- GitHub comments or PR automation.
- Generic static code analysis.
- Broad performance diagnostics beyond N+1.
- Multiple finding families.
- Production/customer-specific names in public code, docs, fixtures, screenshots, or reports.

## 3. Target user

A backend Java developer working on a Spring Boot/Hibernate service who sees slow endpoints and needs a concrete explanation of repeated lazy-loading queries plus a practical fix path.

## 4. Demo story

The local demo uses a neutral ecommerce domain:

- `Customer`
- `Order`
- `OrderItem`
- `Product`

The broken endpoint is:

```text
GET /orders
```

It loads parent orders and then lazily touches child associations during DTO mapping or serialization, producing an obvious N+1 query pattern.

A fixed endpoint or fixed mode must also exist:

```text
GET /orders-fixed
```

It applies one recommended fix path and proves query count reduction.

## 5. Architecture

### 5.1 Collector

The Collector runs inside the Spring Boot demo app and captures SQL events per request. Initial implementation may be manually wired; reusable starter packaging can follow after the loop works.

Responsibilities:

- Capture SQL statements executed during a request.
- Normalize SQL so repeated shapes group together.
- Preserve raw SQL where feasible.
- Capture duration per SQL execution.
- Capture ordered sequence numbers.
- Capture stack frames for source mapping.
- Correlate events to one request/transaction.
- Emit one Evidence JSON file at request end.

Non-responsibilities:

- Diagnose findings.
- Recommend fixes.
- Send data to any external service.

### 5.2 Evidence JSON

Evidence JSON is the contract between runtime collection and diagnosis. It is owned by InsightJ and must not depend on external product schemas.

Minimum shape:

```json
{
  "schemaVersion": "1.0",
  "transactionId": "GET /orders",
  "startedAt": "2026-05-09T00:00:00Z",
  "durationMs": 1530,
  "events": [
    {
      "sequence": 1,
      "sqlNormalized": "select ... from order_items where order_id = ?",
      "sqlRaw": "select ... from order_items where order_id = 123",
      "durationMs": 3.4,
      "stackFrames": [
        "com.example.orders.OrderMapper.toDto(OrderMapper.java:42)"
      ]
    }
  ]
}
```

Required rules:

- `schemaVersion` is required and starts at `1.0`.
- `transactionId` is required.
- `events` is required and ordered by `sequence`.
- Each event requires `sqlNormalized`, `sqlRaw`, `durationMs`, and `stackFrames`.
- Evidence emission must be request-scoped.
- Concurrent requests must not mix events.

### 5.3 Doctor / Diagnosis

The Doctor is pure Java logic in `insightj-core`. It consumes Evidence JSON/domain records and emits findings.

Detection rule for MVP:

1. Consider one transaction/request at a time.
2. Ignore non-SELECT SQL.
3. Group SELECT events by normalized SQL.
4. Detect repeated SELECT groups above threshold.
5. Choose the most credible repeated pattern.
6. Attach source mapping and certainty.

Recommended default threshold:

- Finding threshold: repeated normalized SELECT count `>=20`.
- Strong demo threshold: repeated count `>50` and total query count `>100`.

Finding type:

```text
REPEATED_SELECT_N_PLUS_ONE
```

Certainty values:

- `confirmed`: threshold met, useful application stack frame exists, repeated child lookup pattern is clear.
- `likely`: threshold met and user-code frame exists, but relationship inference is weaker.
- `possible`: threshold met but source mapping or relationship inference is weak.

The Doctor must not require Spring, Hibernate, a database, or a running web server.

### 5.4 Source mapping

Source mapping identifies the likely user-code location responsible for repeated lazy traversal.

Priority order:

1. DTO mapper.
2. Serializer-adjacent domain getter.
3. Service method.
4. Controller method.
5. Repository method.
6. `unknown`.

Framework/internal frames must be de-prioritized, including Spring, Hibernate, datasource-proxy, servlet container, and Jackson internals.

InsightJ must not fake precision. If stack evidence is weak, downgrade certainty and use language like `likely location` or `suspected traversal`.

### 5.5 Fix Engine

The Fix Engine converts findings into recommended fix options. It does not modify source code in the MVP.

Required fix options:

- DTO projection.
- `@EntityGraph`.
- `JOIN FETCH`.

Each recommendation must include:

- Name.
- When to use it.
- Short implementation sketch or snippet.
- Tradeoff.
- Expected impact.

Recommendations must be Spring/JPA-specific and tied to the observed evidence.

### 5.6 Validation

Validation proves that a fix improves runtime behavior.

Primary metric:

- SQL query count.

Secondary metric:

- Endpoint latency, used as supporting evidence only because local machines vary.

The MVP must compare broken and fixed paths:

- Broken path: `GET /orders`.
- Fixed path: `GET /orders-fixed` or equivalent documented mode.

Validation report must show:

- Broken total query count.
- Fixed total query count.
- Repeated SELECT count before fix.
- Whether the finding disappeared after fix.
- Latency before/after when available.

## 6. Solution report JSON

The report is the source of truth consumed by CLI presentation.

Minimum shape:

```json
{
  "schemaVersion": "1.0",
  "summary": {
    "transaction": "GET /orders",
    "totalQueryCount": 174,
    "durationMs": 1530
  },
  "findings": [
    {
      "type": "REPEATED_SELECT_N_PLUS_ONE",
      "certainty": "confirmed",
      "transaction": "GET /orders",
      "location": "com.example.orders.OrderMapper.toDto(OrderMapper.java:42)",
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
          "example": "select new ..."
        },
        {
          "name": "@EntityGraph",
          "whenToUse": "Best when loading an aggregate intentionally.",
          "example": "@EntityGraph(attributePaths = ... )"
        },
        {
          "name": "JOIN FETCH",
          "whenToUse": "Best for explicit query-level fetch control.",
          "example": "select o from Order o join fetch o.items"
        }
      ],
      "expectedImpact": "Reduce repeated child SELECTs to one deliberate fetch plan or projection query."
    }
  ],
  "validation": {
    "before": {
      "transaction": "GET /orders",
      "totalQueryCount": 174,
      "repeatedQueryCount": 149,
      "durationMs": 1530
    },
    "after": {
      "transaction": "GET /orders-fixed",
      "totalQueryCount": 4,
      "repeatedQueryCount": 0,
      "durationMs": 120
    }
  }
}
```

## 7. CLI summary

The CLI is presentation only. JSON remains the source of truth.

Required output fields:

- Finding type.
- Transaction.
- Certainty.
- Likely source location.
- Total query count.
- Repeated query count.
- SQL pattern.
- Likely cause.
- Recommended fixes.
- Validation before/after if present.

CLI must handle normal user errors without Java stack dumps:

- Missing file.
- Invalid JSON.
- Unsupported schema version.
- No findings.

## 8. Local developer workflow

Expected clean-checkout workflow:

```bash
# build and test
./mvnw clean verify

# start dependencies
 docker compose up -d

# run demo
./mvnw -q -pl demo spring-boot:run

# trigger broken endpoint
curl -sS http://localhost:8080/orders >/tmp/orders-broken.json

# inspect generated report
java -jar insightj-cli/target/insightj-cli.jar demo/target/insightj/latest-report.json

# trigger fixed endpoint
curl -sS http://localhost:8080/orders-fixed >/tmp/orders-fixed.json
```

Exact commands may change during implementation, but the final MVP must document a clean local path.

## 9. MVP release definition

The MVP is releasable when all are true:

- A clean local checkout can run the demo.
- Broken endpoint reliably produces an N+1 finding.
- Evidence JSON is emitted and valid.
- Diagnosis works from evidence without Spring/database runtime.
- Solution report includes actionable Spring/JPA fix recommendations.
- Fixed endpoint proves query count reduction.
- CLI summary is readable without opening docs.
- No Sentry dependency/import/schema/integration exists.
- No public fixture or example contains Juan/company-specific production names.
