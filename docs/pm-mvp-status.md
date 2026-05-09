# InsightJ MVP PM Status

Status: accepted MVP gates implemented and live-smoked on legion.

Completed gates:
- Repo-root build is clean with `mvn -q -DskipTests package`.
- Demo Spring Boot/Hibernate `/orders` emits real InsightJ Evidence JSON via datasource-proxy instrumentation.
- CLI detects repeated SELECT N+1 from that live `/orders` evidence.
- `/orders-fixed` uses join fetch loading and reduces the finding to zero.
- `tests/smoke/validate-local-mvp.sh` proves build, live before/after HTTP calls, evidence files, CLI output, and absence of Sentry references.
- No Sentry dependency is present.

Next backlog after MVP:
- Add regression tests around the Spring starter filter/listener without booting the full demo.
- Improve N+1 finding grouping so product/customer/item repeated selects can be summarized into one endpoint-level finding.
- Add README copy showing the exact live smoke command and expected excerpts.
