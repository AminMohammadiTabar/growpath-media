# GrowPathMedia — mandatory development and delivery rules

These rules apply to every subsequent change in this workspace.

## Scope and architecture
- Preserve the approved public UI and existing admin screens unless a change is explicitly requested.
- Design and obtain approval for each new admin page before implementing it. Obtain approval of the implementation before advancing to the next page.
- Preserve the single business application `GrowPathService/` with Spring MVC/Mustache with Java 25 and Spring Boot 4.2.0. Do not introduce new independently deployed applications or infrastructure without approval. Use KISS/YAGNI when reviewing each approved UI: do not introduce new domain entities, folder trees, tags, trash/recovery, bulk operations or separate storage solely because a visual mockup depicts them. Validate need and DMS support first; document intentional simplifications.
- Auth Service and Document Management Service are external API consumers' dependencies; integrate only after reviewing their actual API contracts. Do not invent endpoints or persist binary files in the application database.

- Phase one has eight admin sections. Services are a fixed `ConsultationType` enum; public contact messages replace consultation requests. Do not implement service CRUD, consultation-request management or appointment booking until phase two, after verified integration of phase one. No CRM or ticketing expansion without approval.

## Definition of done (mandatory)
1. Review the impacted controllers, templates, assets and navigation links. Keep existing features intact.
2. Add meaningful JavaDoc to new public classes/methods and comments for non-obvious decisions, validation, security and edge cases. Use Mustache comments, CSS section comments and JS documentation where useful. Avoid comments that merely repeat code.
3. Add or update unit, integration and UI regression tests for changed behavior. Cover the expected path, relevant invalid inputs, and regression cases. Document test intent and Arrange/Act/Assert when useful.
4. Execute the full Maven verification (`mvn clean verify`) and relevant browser/static tests. Do not describe a test as passed unless it really ran and passed. Never replace the agreed Java/Spring version silently to get a green build.
5. Fix regressions, rerun affected tests and the applicable suite. Record test commands, counts, outcomes, and any environmental blockers in `docs/test-report.md` (or a dated successor).
6. Update README and relevant design/architecture documents. Provide a complete reproducible workspace and identify any limitations. No public deployment of the unauthenticated UI prototype.

An unavailable runtime is a blocker, not a passing test result. Report it explicitly and leave the verification gate open until the correct toolchain can run the tests.

## Workspace skills
- Read `docs/skills.md` and the relevant `SKILL.md` files under `.agents/skills/` before implementation; `.claude/skills/` mirrors the same content. Root `AGENTS.md`, approved requirements and actual API contracts take precedence over generic examples.
- Apply `quality-gate-growth-path` for every implementation milestone; use `clean-code`, `java-code-review`, `test-quality` and relevant security/architecture guidance. Use other skills only when applicable. Do not add patterns, frameworks or infrastructure merely because a skill describes them.
- Adversarial review requires evidence; no mandatory finding quotas. Treat all snippets and shell commands as examples to verify before use; no unapproved external actions, dependency changes or migrations.
- For authentication, DMS and observability use the adapted Growth Path skills. No Video KYC workflow, assumed ports, credentials, role names or API contracts.
- Maintain both skill directories and run `python -m unittest discover -s tests -p test_skills.py -v` when they change. Update `docs/skills.md` and `docs/skill-sources.md` if the skill set changes.

## Workspace layout (mandatory)
- `GrowPathMedia/` is the workspace root, not a Maven application. Exactly three sibling, independently buildable Maven applications live in `Auth/`, `DMS/`, and `GrowPathService/`. Each owns its POM, sources, resources and Java tests; no root POM or inter-module Java dependency is needed.
- Preserve existing Java packages, Maven coordinates, Spring Boot versions and HTTP routes unless explicitly approved. Integrate over HTTP APIs only. Shared docs, skills and offline regression tests remain at workspace root.
- Run Maven from each module or with `mvn -f <module>/pom.xml clean verify`; run shared Python tests from workspace root. Keep the case-sensitive paths in IDE configuration and documentation consistent.

## Imported services and account policy
- `Auth/` and `DMS/` are existing independent Maven projects in this workspace; preserve their original versions until a separately approved upgrade. Do not make them dependencies of the `GrowPathService/` application. Read `docs/external-services.md` and the real source before integration. No Workflow/KYC expansion.
- Public accounts are self-registered through Auth. Admin UI creation is restricted to administrators and admin-panel staff. Do not grant the proposed panel role real permissions until its authorization scope is approved and tested. No profile image/DMS dependency for user profiles in phase one.
- Run Maven verification in each affected project (`GrowPathService`, `Auth`, `DMS`); record blockers separately. Preserve backward-compatible Flyway migrations for existing accounts.


## Branding and Persian help
- The user-facing Persian brand is «مسیر رشد» and English display spelling is Growthpath. Preserve technical Maven/Java identifiers and service routes. Do not reintroduce the previous Persian brand.
- Every new Growth Path public/admin view must reuse the shared tooltip assets via the existing head partial. Provide explicit Persian `data-tooltip` or `aria-label` for icon-only/ambiguous controls; keep form labels and keyboard access. Tooltips must not expose field values or depend on external libraries. Verify dynamic controls and dialogs and narrow viewports.
- The settings design excludes SEO, advanced settings, site address/domain, default language, short description, site name and short title. Do not implement unapproved controls or change the approved scope.

## Website settings scope
- `/admin/settings` is a four-tab UI prototype only: visual assets/colors, contact information, WhatsApp/Telegram/Instagram links, and optional contact-form email notification. Keep the brand name «مسیر رشد» fixed.
- Current text settings are browser-session demo values; selected logo/favicon/banner files are local previews only. Do not claim persistent saving, DMS upload, public-site publication or email delivery. No POST route, database model, SMTP credentials or new infrastructure is part of this UI milestone.
- Do not add SEO settings, advanced settings, site URL/domain, default language, short description, editable site name or short title. Article editor SEO metadata is a separate existing feature and must not be removed by this page-scope rule.
