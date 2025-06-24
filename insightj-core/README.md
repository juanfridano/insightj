# insightj-core

Core runtime module for InsightJ.

Goals:
- Collect SQL query traces during Hibernate/JPA runtime
- Track repeated entity loads and potential N+1 patterns
- Maintain per-request query context using thread-local or MDC
- Framework-agnostic (no Spring Boot dependency)
- Shared foundation for all runtime integrations
