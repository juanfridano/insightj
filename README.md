# InsightJ

InsightJ is a runtime-based diagnostics tool for detecting JPA and Hibernate performance issues.

Goals:
- Detect N+1 queries and unnecessary eager fetching
- Provide structured insights during development and CI builds
- Work with Spring Boot, with plans to support Micronaut and Quarkus
- Available as a Maven plugin and runtime library
- Designed for minimal intrusion and clean integration

Modules:
- insightj-core: shared runtime tracing logic
- insightj-spring-boot: Spring Boot auto-configuration
- insightj-maven-plugin: Maven goal to verify performance during build
