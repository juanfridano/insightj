# InsightJ Competitive Positioning

## MVP frame

InsightJ is a narrow runtime doctor for Spring Boot 3 / Java 17 / Hibernate 6 database behavior.

Day-7 MVP goal:

> Turn one real endpoint's repeated SQL evidence into a source-guided N+1 explanation, ranked Spring/JPA fix recommendations, and a before/after validation report.

InsightJ must own the evidence collector. No Sentry dependency, import path, or integration is part of the MVP.

## Competitor comparison

### Hypersistence Optimizer

Hypersistence Optimizer is the strongest direct Hibernate/JPA competitor. It has broad mapping, configuration, query, connection, fetching, and runtime-event coverage, including N+1-related events.

**Strengths**
- Deep Hibernate/JPA expertise and credibility.
- Broad rule/event catalog beyond N+1.
- Mature educational ecosystem.
- Good fit for teams already investing in Hibernate tuning discipline.

**InsightJ wedge**
- Narrower but more endpoint/story oriented.
- Focuses on request-scoped runtime evidence: “this endpoint did these repeated queries.”
- Produces a solution report with evidence, likely cause, ranked fixes, and validation.
- Should not claim Hypersistence lacks runtime analysis; instead claim InsightJ optimizes for the developer loop from symptom to validated fix.

### QuickPerf

QuickPerf is closer to test/CI SQL performance guardrails. It uses annotations such as expected/max SELECT counts and same-select detection, and can suggest Spring Data JPA `@EntityGraph` when N+1 is presumed.

**Strengths**
- Simple test-time enforcement.
- Good for preventing regressions in CI.
- Documents performance expectations alongside tests.
- Has Spring/Hibernate-aware hints.

**InsightJ wedge**
- Does not require prewritten test annotations to discover the issue.
- Starts from runtime request/transaction evidence.
- Produces JSON/CLI diagnosis and fix guidance rather than only failing a test expectation.
- Can later complement test guardrails by turning discovered runtime issues into regression tests.

## Safe claims after Day 7

Only use these if the Day-7 acceptance criteria are actually met:

- InsightJ detects repeated SELECT / N+1-style behavior for Spring Boot 3 + Hibernate 6.
- InsightJ captures runtime SQL evidence per request/transaction using its own collector.
- InsightJ produces a JSON solution report with evidence, likely cause, and recommended Spring/JPA fixes.
- InsightJ has a CLI summary that explains the finding without requiring docs.
- InsightJ can demonstrate before/after validation on the demo app.
- InsightJ is focused on one finding: `REPEATED_SELECT_N_PLUS_ONE`.
- In the demo, the recommended fix reduces query count from over 100 to under 10.
- If source mapping succeeds: InsightJ identifies the likely application stack frame involved in repeated lazy loads.
- If source mapping is weak: InsightJ identifies the transaction and repeated SQL pattern, and reports the best available application frame when visible.

## Forbidden claims for MVP

Do not claim:

- Better than Hypersistence Optimizer.
- Replaces Hypersistence Optimizer.
- Detects all Hibernate performance problems.
- Automatically fixes N+1.
- Always identifies the exact line of code.
- Works on any Java app.
- Works on Spring Boot 2 / Hibernate 5.
- Production-ready or low-overhead in production.
- Supports Sentry, Datadog, New Relic, APM imports, or integrations.
- Supports row-by-row delete storms.
- Supports IDE, GitHub, GitLab, dashboard, or SaaS workflows.
- Validates fixes in arbitrary customer applications.
- Guarantees a recommended fix is safe.
- Fully understands arbitrary entity relationships/source code.

## Demo-story recommendation

The Day-7 demo should not sell “we invented N+1 detection.” Competitors already cover parts of that.

Sell the smoother developer loop:

1. Run neutral ecommerce demo endpoint: `GET /orders`.
2. Show bad runtime evidence: over 100 queries, repeated child SELECT pattern, high latency.
3. Run InsightJ collector and CLI.
4. Show solution report:
   - transaction name
   - repeated SQL pattern
   - repeated query count and total query count
   - likely source frame/context if available
   - likely cause: lazy collection traversal during mapping/serialization
   - ranked fixes: DTO projection first, `@EntityGraph` / `JOIN FETCH` second
5. Apply one fix.
6. Re-run endpoint.
7. Show validation: under 10 queries and materially lower latency.

Recommended positioning line:

> InsightJ is the runtime cousin to Hibernate tuning tools: it shows this exact endpoint did this exact repeated DB behavior, where it likely came from, how to fix it, and whether the fix worked.
