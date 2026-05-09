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

Analyze the included evidence sample from the repo root:

```bash
./scripts/insightj-cli --evidence samples/n-plus-one-evidence.json --output target/insightj-report.json
```

Expected output includes:

```text
InsightJ analysis for GET /api/orders (txn-orders-1)
Queries analyzed: 27
Findings: 1

1) REPEATED_SELECT_N_PLUS_ONE [LIKELY]
   Location: dev.insightj.demo.web.OrderMapper.toResponse(OrderMapper.java:18)
```

Dependency-free smoke check for this environment:

```bash
python3 scripts/smoke-nplusone.py
```

## Spring Boot/Hibernate demo app

The `demo` module is a concrete Spring Boot 3 / Hibernate 6 app with a deliberately lazy `/orders` endpoint. It can run without external infrastructure using the `local` profile and H2:

```bash
mvn -q -pl insightj-core,insightj-spring-boot-starter -am install -DskipTests
mvn -q -f demo/pom.xml spring-boot:run -Dspring-boot.run.profiles=local
curl 'http://localhost:8080/orders?limit=25'
```

For a Postgres-backed run, start the included compose file and omit the `local` profile:

```bash
docker compose up -d postgres
mvn -q -pl insightj-core,insightj-spring-boot-starter -am install -DskipTests
mvn -q -f demo/pom.xml spring-boot:run
```

## Evidence schema v0

`EvidenceBatch` is a JSON object containing service metadata, transaction metadata, and `events[]`. Each `EvidenceEvent` captures SQL text, normalized SQL, operation, duration, timestamp, request path, stack frames, and tags. See `samples/n-plus-one-evidence.json` for the canonical MVP fixture.
