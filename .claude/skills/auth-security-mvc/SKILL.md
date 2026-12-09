---
name: auth-security-mvc
description: Integrate or review Growth Path MVC authentication, authorization and external Auth API calls.
---
# Growth Path — authentication and MVC

Adapted from the supplied `auth-security-mvc` skill. Read root `AGENTS.md`, `security-audit`, `spring-boot-patterns`, `java-code-review`, `api-contract-review` and `test-quality` first.

- Auth is an external API dependency. Inspect its actual code and API contract before implementation. Do not invent token formats, endpoints, roles, registration details or credential storage. Growth Path must not implement its own password store or authentication service.
- Public published content is readable by guests; likes and comments require authenticated membership. Only the administrator may access administrative operations. Check authorization at the server, not just in Mustache or JavaScript.
- If session/cookie authentication is adopted, keep CSRF protection on all state-changing endpoints, prevent session fixation, and use secure cookie settings suitable for deployment. Validate redirect targets. Protect tokens and credentials from browser exposure and logs.
- Keep sensitive family and consultation information restricted. Never disclose password hashes, secrets, CSRF/session tokens or private request details in logs or error responses.
- Until integration is implemented, preserve the loopback-only prototype and clearly label demo functionality. Do not treat demo access as production security.
- Test success, anonymous and unauthorized access, CSRF where applicable, expired credentials, upstream failure and role boundaries. Report only observed results.
