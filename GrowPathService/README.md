# GrowPathService — مسیر رشد

Independent Java 25 / Spring Boot 4.2.0 Maven application. Spring MVC and Mustache render the public and admin UI; the existing Java packages and Maven coordinates remain unchanged. Auth and DMS are independent sibling applications, not Maven dependencies.

Run from this directory with JDK 25 and Maven:

```bash
mvn spring-boot:run
mvn clean verify
```

Local UI: `http://localhost:8080`; do not expose the prototype publicly. Live authentication, DMS, database persistence and publication remain pending. See [workspace README](../README.md), [testing guide](../docs/testing.md) and [external API contracts](../docs/external-services.md). Run shared Python regression tests from the workspace root.
