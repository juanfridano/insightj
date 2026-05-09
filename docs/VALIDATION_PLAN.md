# InsightJ Local MVP Validation Plan

Goal: prove the local MVP can diagnose a Hibernate/JPA repeated `SELECT` N+1 pattern from InsightJ Evidence JSON, without Sentry or GitHub dependencies.

## Scope

- Input: local `EvidenceBatch` JSON file.
- Engine: `RepeatedSelectNPlusOneDetector` in `insightj-core`.
- Output: human CLI summary and machine-readable `SolutionReport` JSON.
- Threshold assumption: a normalized `SELECT` repeated at least 20 times in one transaction is an N+1 candidate.

## Validation fixtures

### Positive fixture

File: `samples/validation/n-plus-one-orders.json`

Evidence shape:

- Transaction: `GET /orders`
- Total SQL events: 22
- Parent order query: 1
- Repeated lazy customer lookup: 21 events with normalized SQL:
  - `select c.id, c.name from customers c where c.id = ?`
- Representative user-code stack frame:
  - `dev.insightj.demo.web.OrderMapper.toDto(OrderMapper.java:14)`

Expected human CLI output includes:

```text
Findings: 1
Repeated SELECTs: 21/22
Location: dev.insightj.demo.web.OrderMapper.toDto(OrderMapper.java:14)
SQL pattern: select c.id, c.name from customers c where c.id = ?
```

Expected JSON output includes:

```json
{
  "findings": [
    {
      "type": "REPEATED_SELECT_N_PLUS_ONE",
      "certainty": "LIKELY",
      "evidence": {
        "repeatedQueryCount": 21,
        "totalQueryCount": 22,
        "sqlPattern": "select c.id, c.name from customers c where c.id = ?"
      }
    }
  ]
}
```

### Negative fixture

File: `samples/validation/not-n-plus-one-orders.json`

Evidence shape:

- Transaction: `GET /orders`
- Repeated normalized customer `SELECT`: 19 events, below threshold.
- Repeated `INSERT` events: ignored by the N+1 detector.

Expected human CLI output includes:

```text
Findings: 0
No repeated SELECT N+1 patterns found.
```

Expected JSON output includes:

```json
{
  "findings": []
}
```

## Smoke validation

Run from repo root:

```bash
tests/smoke/validate-local-mvp.sh
```

The script builds the CLI, runs the positive and negative fixtures, checks human output, checks JSON output, and prints:

```text
InsightJ local MVP smoke validation passed.
```

## Manual CLI examples

```bash
mvn -q -pl insightj-cli -am package
mvn -q -pl insightj-cli dependency:copy-dependencies
CP="insightj-cli/target/classes:insightj-core/target/classes:insightj-cli/target/dependency/*"
java -cp "$CP" dev.insightj.cli.InsightJCli --input samples/validation/n-plus-one-orders.json
java -cp "$CP" dev.insightj.cli.InsightJCli --input samples/validation/n-plus-one-orders.json --json
java -cp "$CP" dev.insightj.cli.InsightJCli --input samples/validation/not-n-plus-one-orders.json
```

## Next validation additions

- Add a fixture where the repeated query has no user-code stack; expect `certainty=POSSIBLE` and `location=unknown user-code frame`.
- Add a fixture with two repeated `SELECT` patterns; expect findings sorted by repeated count descending.
- Once datasource collection exists, capture evidence from the demo `/orders?limit=100` endpoint and compare its output to the synthetic positive fixture.
