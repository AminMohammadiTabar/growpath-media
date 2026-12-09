---
name: http-observability
description: Review safe HTTP request tracing and logging for Growth Path and its external Auth and DMS API clients.
---
# Growth Path — HTTP observability

Adapted from the supplied `http-observability` skill. Read `logging-patterns`, `security-audit`, `test-quality` and root `AGENTS.md` before logging changes.

- Keep logs proportionate to a small monolith; use existing Spring Boot logging facilities. Introduce structured logging, request timing or correlation IDs when required, not external observability infrastructure by default.
- Validate incoming request IDs before propagation; generate a safe ID if needed and clear MDC reliably. Do not log full query strings, bodies, passwords, cookies, Authorization/CSRF headers, video bytes, session IDs, personal emails or full submitted filenames.
- Trust forwarded IP headers only from explicitly trusted proxies that strip spoofable headers. Do not assume a proxy exists in the local environment.
- Log safe action/outcome identifiers, status and duration for external API calls where useful. Logs are not an audit history; use the agreed JPA auditing and selective Envers approach when implemented.
- Keep personal details and consultation content out of logs. Do not weaken authentication for documentation endpoints or add Swagger unless needed and approved.
- Test redaction, correlation, error paths, MDC cleanup and proxy-header spoofing where relevant. Report actual executed results.
