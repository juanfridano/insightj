# InsightJ

Local-first MVP for runtime Hibernate/JPA diagnostics.

## MVP target
Show something working locally: collect/runtime-analyze evidence for Spring Boot 3 / Java 17 / Hibernate 6 N+1 query problems, produce InsightJ Evidence JSON, run diagnosis, and print a CLI summary.

## Architecture direction
Collector -> InsightJ Evidence JSON -> Doctor/Diagnosis -> Fix Engine -> Validation

## Current hard constraints
- No Sentry dependency in the product path.
- Start locally in this repo; GitHub can come later.
- MVP needs to be runnable and demonstrable, not just planned.

## Local demo

Analyze the included evidence sample:

```bash
mvn -pl insightj-cli -am compile exec:java \
  -Dexec.mainClass=dev.insightj.cli.InsightJCli \
  -Dexec.args="--evidence samples/n-plus-one-evidence.json --output target/insightj-report.json"
```

Expected output includes:

```text
InsightJ analyzed 27 SQL events for GET /api/orders
Found 1 possible N+1 issue(s):
1. REPEATED_SELECT_N_PLUS_ONE at dev.insightj.demo.web.OrderMapper.toResponse(OrderMapper.java:18)
```

Dependency-free smoke check for this environment:

```bash
python3 scripts/smoke-nplusone.py
```

## Evidence schema v0

`EvidenceBatch` is a JSON object containing service metadata, transaction metadata, and `events[]`. Each `EvidenceEvent` captures SQL text, normalized SQL, operation, duration, timestamp, request path, stack frames, and tags. See `samples/n-plus-one-evidence.json` for the canonical MVP fixture.
