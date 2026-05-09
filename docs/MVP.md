# InsightJ MVP

## Goal
A local runnable prototype that detects at least one Hibernate/JPA N+1 pattern from runtime/evidence input and emits:
1. InsightJ Evidence JSON
2. diagnosis result
3. CLI summary with likely cause and suggested fix direction

## Initial scope
- Spring Boot 3
- Java 17
- Hibernate 6
- N+1 detection only
- Owned collector/evidence format
- Local CLI/demo path

## Out of scope for MVP
- Sentry integration
- generic code insight
- cloud service
- polished UI
