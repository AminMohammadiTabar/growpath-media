# Skill sources and provenance

Source: user-provided `video_kyc_skills_bundle(1).zip`. The following general skills and their supplied supporting files were copied from `.agents/skills/` without editing, except the `jspecify` entry-point metadata name, normalized from `jspecify-skill` to `jspecify` to match its directory. Upstream attribution and declared license are recorded below from the supplied `THIRD_PARTY_SKILLS.md`; not independently verified. Project-specific notes from the old workspace have been removed from the attribution table.

| Skill | Source repository | Declared license |
| --- | --- | --- |
| `git-commit` | [decebals/claude-code-java](https://github.com/decebals/claude-code-java) | MIT |
| `changelog-generator` | decebals/claude-code-java | MIT |
| `issue-triage` | decebals/claude-code-java | MIT |
| `java-code-review` | decebals/claude-code-java | MIT |
| `api-contract-review` | decebals/claude-code-java | MIT |
| `concurrency-review` | decebals/claude-code-java | MIT |
| `performance-smell-detection` | decebals/claude-code-java | MIT |
| `test-quality` | decebals/claude-code-java | MIT |
| `maven-dependency-audit` | decebals/claude-code-java | MIT |
| `security-audit` | decebals/claude-code-java | MIT |
| `architecture-review` | decebals/claude-code-java | MIT |
| `solid-principles` | decebals/claude-code-java | MIT |
| `design-patterns` | decebals/claude-code-java | MIT |
| `clean-code` | decebals/claude-code-java | MIT |
| `spring-boot-patterns` | decebals/claude-code-java | MIT |
| `java-migration` | decebals/claude-code-java | MIT |
| `logging-patterns` | decebals/claude-code-java | MIT |
| `jspecify` | [sivaprasadreddy/sivalabs-agent-skills](https://github.com/sivaprasadreddy/sivalabs-agent-skills) | MIT |
| `adversarial-reviewer` | [alirezarezvani/claude-skills](https://github.com/alirezarezvani/claude-skills) (`engineering-team/skills/adversarial-reviewer`) | MIT |

## Adaptations

`auth-security-mvc`, `dms-file-safety`, `http-observability` and `quality-gate-growth-path` were adapted from the user-supplied bundle. The last replaces `quality-gate-video-kyc`. No upstream license is asserted for these project-specific skills beyond the supplied material.

The Video KYC workflow skill and microservices architecture skill were not imported. The existing Growth Path development contract remains authoritative in `AGENTS.md`.
