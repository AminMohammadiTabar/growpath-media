---
name: quality-gate-growth-path
description: Enforce Growth Path's agreed development, review, testing and delivery criteria for each approved implementation stage.
---
# Growth Path quality gate

Adapted from `quality-gate-video-kyc` and the existing Growth Path `AGENTS.md`. Apply relevant sections of `architecture-review`, `java-code-review`, `adversarial-reviewer`, `security-audit`, `concurrency-review`, `test-quality`, `api-contract-review` and `maven-dependency-audit`. Findings must have evidence; never invent issues to satisfy a quota.

1. Confirm the approved scope and preserve existing UI, routes, assets, Java 25, Spring Boot 4.2.0, MVC and Mustache. Keep one deployable application; Auth and DMS remain external HTTP dependencies.
2. Review changed classes, templates, CSS, JS, configuration and navigation. Use meaningful JavaDoc and comments explaining non-obvious decisions; add comments to tests describing their intent. Avoid speculative abstractions.
3. Write or update relevant unit, integration, and UI regression tests. Cover invalid inputs, authorization and failure cases when applicable. Distinguish real server tests from offline template/browser fixtures.
4. Run `mvn clean verify` with the agreed JDK and run applicable browser, JS, and structural checks. Fix failures and rerun. Missing tooling or dependency access is a blocker, not a pass. Do not silently downgrade versions.
5. Update README, `docs/services.md`, `docs/project-status.md`, `docs/testing.md` and `docs/test-report.md` where relevant; record exact commands, counts, outcomes, findings, fixes and limitations. Preserve prior reports and logs.
6. Deliver a reproducible workspace and obtain user approval of implementation before the next page design. Never deploy the unauthenticated prototype publicly.
