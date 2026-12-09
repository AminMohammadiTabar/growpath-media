# Document Management Service — imported from Video Identity Verification

Independent Maven project: Java 25, Spring Boot 4.1.2 (original version). Source, migrations, tests, Dockerfile and wrapper retained. See `../docs/external-services.md` for the real file endpoints, scope and limits. Growth Path integration is not active.

Local run from this directory with `DMS_API_PASSWORD` set to a unique secret: `mvn spring-boot:run -Dspring-boot.run.profiles=h2`. Default port 8081; H2 profile binds to loopback. `DMS_STORAGE_ROOT` selects local binary storage. Optional AUTH_SERVICE credentials must be distinct and match Auth configuration. Do not give Growth Path the DMS administrator account; configure a scoped service client before integration.

Verify with `mvn clean verify` or the original Maven wrapper. PostgreSQL integration tests may additionally require Docker/database configuration. No new DMS behavior was implemented in this milestone.
