# Auth Service — imported from Video Identity Verification

Independent Maven project: Java 25, Spring Boot 4.1.2 (original version). In this workspace only the optional profile fields and their V7 migrations/tests were added; KYC workflow, registration, account bootstrap and authorization are unchanged. See `../docs/external-services.md` for the verified contracts and missing staff-management API. Do not deploy the KYC service as Growth Path authentication until adapted and tested.

Local run (H2): `mvn spring-boot:run -Dspring-boot.run.profiles=h2 -Dspring-boot.run.arguments=--server.port=8082`. PowerShell: quote the `-D...` arguments as needed. Run from this directory. The explicit port avoids collision with Growth Path on 8080. For existing KYC integration configure `AUTH_DMS_URL`, `AUTH_DMS_USERNAME`, `AUTH_DMS_PASSWORD` separately. Admin bootstrap is opt-in via `AUTH_BOOTSTRAP_ADMIN_ENABLED`, `AUTH_BOOTSTRAP_ADMIN_EMAIL`, `AUTH_BOOTSTRAP_ADMIN_PASSWORD`; use unique credentials. No secrets are supplied.

Verify with `mvn clean verify` or the Maven wrapper. The December 9, 2026 run passed 32 tests, including the profile and H2 migration tests. Two optional database tests were skipped. See the [verification report](../docs/test-report.md#verification-2026-12-09).
