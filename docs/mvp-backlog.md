# InsightJ MVP Backlog — Days 1–7

## Hard scope guardrails

InsightJ MVP is a narrow runtime-evidence-to-fix loop for Spring/Hibernate N+1 issues.

### In scope
- Java 17+
- Spring Boot 3.x
- Hibernate 6.x
- One finding only: `REPEATED_SELECT_N_PLUS_ONE`
- InsightJ-owned Spring Boot collector
- Evidence JSON
- Diagnosis/Doctor layer
- Fix recommendation layer
- Validation through before/after query count and latency
- JSON solution report
- CLI summary

### Out of scope
- Sentry dependency, import, integration, or product path
- IDE plugin
- GitHub/GitLab comments
- SaaS dashboard
- alerts
- multi-user/org management
- multiple findings
- Java agent
- broad static/code-quality analysis
- public use of Juan/company-specific production names

### Product loop

```text
InsightJ Collector -> Evidence JSON -> Diagnosis -> Fix Recommendation -> Validation -> CLI/JSON report
```

Every MVP task must support this loop. If it does not, defer it.

## Public demo domain

Use neutral ecommerce names only:
- `customers`
- `orders`
- `order_items`
- `products`

Do not use production/company-specific names in code, docs, fixtures, screenshots, or reports.

---

## Day 1 — Broken demo app

### Owner
Backend/Core

### Goal
Create a reproducible Spring Boot 3 demo app that exhibits a clear N+1 query problem.

### Deliverables
- `demo/` Spring Boot 3 app
- Postgres Docker setup
- Entities: `Customer`, `Order`, `OrderItem`, `Product`
- Seed data: roughly 500 orders and 3000 order items
- Endpoint: `GET /orders`
- Broken path that lazily touches child associations during DTO mapping or serialization

### Acceptance criteria
- `GET /orders` produces more than 100 SQL queries.
- Target latency is above 1500ms, or at minimum shows a clear measurable slowdown.
- Query count is observable through logs, metrics, or test output.
- Demo runs from clean checkout with clear commands.
- No company-specific names appear.

### QA notes
QA records baseline query count and latency from clean checkout.

---

## Day 2 — Evidence capture

### Owner
Backend/Core

### Goal
Capture runtime SQL evidence from the broken demo using InsightJ-owned instrumentation.

### Deliverables
- Manual datasource-proxy wiring in demo app, before building starter abstraction
- Per-request query capture
- Evidence JSON file written at request end
- Evidence event fields:
  - `transactionId`
  - `sqlNormalized`
  - `sqlRaw`
  - `durationMs`
  - `stackFrames`

### Acceptance criteria
- Every captured query includes request/transaction name, normalized SQL, raw SQL where feasible, duration, and stack trace.
- Evidence file is valid JSON.
- Evidence from `GET /orders` contains repeated SELECT patterns sufficient for N+1 diagnosis.
- No Sentry libraries, schemas, importers, or architectural dependency.

### Infra notes
Keep local startup simple while adding proxy wiring.

---

## Day 3 — Diagnosis layer

### Owner
Backend/Core

### Goal
Build pure logic that detects repeated SELECT N+1 patterns from evidence events.

### Deliverables
- `insightj-core`
- Java records/classes for evidence schema
- Pure diagnosis function with no Spring dependency
- Detection rule:
  - group by transaction
  - group normalized SELECT SQL patterns
  - flag repeated SELECTs above threshold
- Unit tests with synthetic events
- Integration-style test/fixture using demo evidence

### Acceptance criteria
- Synthetic positive fixture produces exactly one `REPEATED_SELECT_N_PLUS_ONE` finding.
- Demo evidence from `/orders` produces one credible N+1 finding.
- Negative fixtures do not trigger false positives.
- Diagnosis layer does not require Spring or a running database.

### QA notes
QA owns positive/negative fixtures and false-positive checks.

---

## Day 4 — Source mapping spike

### Owner
Backend/Core

### Goal
Identify useful user-code stack frames so InsightJ can explain where repeated lazy access likely occurs.

### Deliverables
- Stack-frame filtering logic
- User-code frame detection
- Basic context classifier:
  - mapper
  - serializer
  - service
  - controller
  - repository
  - unknown
- Finding location in report
- Certainty level: `confirmed`, `likely`, or `possible`

### Acceptance criteria
- Demo report points to a recognizable application frame where possible.
- Framework/proxy stack noise is filtered reasonably.
- If exact line is unreliable, language is honest: “likely location” or “suspected traversal,” not fake precision.

### PM notes
PM reviews certainty wording and prevents overclaiming.

---

## Day 5 — Fix recommendation + validation

### Owner
Backend/Core

### Goal
Turn diagnosis into a solution report and prove a fix improves runtime behavior.

### Deliverables
- JSON solution report with:
  - finding type
  - certainty
  - transaction
  - location
  - evidence summary
  - likely cause
  - recommended fixes
  - expected impact
- Recommendation templates:
  - DTO projection
  - `@EntityGraph`
  - `JOIN FETCH`
- Fixed endpoint or fixed code path in demo

### Acceptance criteria
- Broken endpoint remains above 100 queries.
- Fixed endpoint drops below 10 queries.
- Target fixed latency is below 150ms, or shows a large measurable improvement if local variance prevents exact target.
- Report explains what happened, where it likely happened, why it happened, and how to fix it.
- Recommendation is Spring/JPA-specific, not generic advice.

### QA notes
QA validates before/after query count and latency.

---

## Day 6 — Package Spring Boot starter

### Owner
Backend/Core

### Infra/DevEx support
Infra/DevEx

### Goal
Extract collector into reusable `insightj-spring-boot-starter`.

### Deliverables
- Auto-configuration for collector
- Configuration properties:
  - enabled/disabled
  - output path
  - threshold
  - application package prefix if needed for source mapping
- Demo app uses starter dependency instead of manual wiring

### Acceptance criteria
- Adding one dependency plus minimal config enables evidence collection in demo.
- Demo still emits evidence JSON.
- Diagnosis/report flow still works.
- Disable switch works.
- No SaaS/network dependency.

---

## Day 7 — CLI summary

### Owner
Infra/DevEx

### Backend/Core support
Backend/Core provides report schema and sample reports.

### Goal
Provide developer-friendly CLI output from JSON solution reports.

### Deliverables
- `insightj-cli`
- Command that reads JSON solution report
- Human-readable terminal summary showing:
  - finding type
  - endpoint/transaction
  - query count
  - location
  - likely cause
  - fix options
  - validation result if present

### Acceptance criteria
- Developer can understand the issue and next action without reading docs.
- CLI works from checked-in sample report.
- JSON remains source of truth; CLI is presentation only.
- Optional CI mode can exit non-zero when findings are present.

---

## Specialist ownership summary

### PM/Product
Owns scope discipline, acceptance criteria, report wording, certainty language, and demo story.

Immediate PM tasks:
1. Keep this backlog locked unless evidence reveals a real blocker.
2. Define/report-review the JSON solution fields.
3. Reject additions that do not serve the MVP loop.

### Backend/Core
Owns demo app, collector, evidence schema, diagnosis logic, source mapping, fix recommendations, and starter.

Immediate Backend tasks:
1. Build broken demo.
2. Wire datasource proxy.
3. Produce first evidence JSON.

### QA/Reviewer
Owns measurement protocol, fixtures, regression tests, before/after validation, and false-positive checks.

Immediate QA tasks:
1. Define Day 1 measurement protocol.
2. Prepare positive/negative fixture matrix.
3. Validate clean-checkout reproducibility.

### Infra/DevEx
Owns repo structure, Maven build, Docker Compose, CLI packaging, and local workflow.

Immediate Infra tasks:
1. Keep monorepo layout clean.
2. Add Postgres Docker Compose.
3. Ensure one-command local demo startup.

### Research/Competitive
Owns Hypersistence Optimizer and QuickPerf comparison, plus competitive positioning.

Immediate Research tasks:
1. Summarize overlap and differentiation.
2. Keep findings from expanding MVP scope unless a fatal risk is found.

---

## Top risks and mitigations

### Weak source mapping
Mitigation: Day 4 spike is mandatory; use certainty levels and honest language.

### Variable local latency
Mitigation: query count is primary; latency is supporting evidence.

### False positives from legitimate repeated selects
Mitigation: keep MVP conservative; require repeated normalized SELECT within one transaction and include certainty.

### Scope creep
Mitigation: reject anything outside Collector -> Evidence JSON -> Diagnosis -> Fix Recommendation -> Validation.

### Premature starter polish
Mitigation: Day 2 manual wiring first; starter extraction waits until Day 6.

## Current PM status

Status: ready for Backend/Core Day 1 implementation.

Blockers needing Juan: none currently.
