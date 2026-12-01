<!--
Sync Impact Report
- Version change: no prior constitution → 1.0.0 (initial ratification).
- Principles added: contract and data compatibility; minimal in-place migration;
  secure administration; H2 backup and cutover safety; evidence-led verification.
- Added sections: Migration Mode, Target Technology Stack, Additional Constraints,
  Development Workflow and Quality Gates, Governance.
- Removed sections: none.
- Templates: creating-implementation-plan/templates/plan-template.md — reviewed,
  no change required; feature-inventory/templates/spec-template.md — reviewed,
  no change required; breaking-down-tasks task template — not found, follow up
  if a project task template is introduced.
- Follow-up: select and record the exact latest stable Quarkus version during
  implementation after checking official compatibility; resolve any required
  authentication-provider choice before implementing protected shutdown.
-->
# Homelab Planner Constitution

## Migration Mode

**Mode**: UPGRADE

**Justification**: Migrate the existing runnable application in place, retaining
the current module boundaries and business logic while replacing Spring runtime
adapters with Quarkus equivalents. This is not a domain rewrite.

## Core Principles

### I. Preserve External and Persisted Contracts

All frozen REST paths, methods, status codes, JSON shapes, error message fields,
browser URLs and user-visible workflows MUST remain compatible. Preserve the
H2 table names, columns, JSON payload representation, field names, enum values,
legacy deserialization, and snapshot semantics. A breaking API or persisted-data
change is outside this migration and requires explicit approval before work
continues. These contracts are the application's compatibility boundary.

### II. Keep the Migration Minimal and Layered

Keep the `domain`, `application`, `persistence`, and `web` module boundaries
unless a demonstrated Quarkus build or runtime constraint requires a narrowly
scoped adjustment. Replace only framework-bound wiring and adapters needed for
the target runtime; do not refactor framework-independent business behavior or
change the UI unnecessarily. Do not modify CI, infrastructure, or Docker
configuration, and do not delete files without approval. This limits migration
risk and keeps unrelated legacy cleanup separate.

### III. Secure Administrative Operations

The retained shutdown operation MUST require an authenticated principal with
the administrator role. Unauthenticated callers MUST receive 401 and
authenticated non-administrators MUST receive 403. Credentials and identity
configuration MUST remain external to source control; hardcoded credentials
and unrestricted shutdown are prohibited. The identity integration is not
preselected here: resolve any provider choice that materially affects runtime
or operations before implementing it.

### IV. Protect Existing H2 Data

Before any target runtime accesses the existing H2 database, create a verified
backup. Run compatibility and persistence checks against a separate working
copy; retain the original untouched until the target has passed verification.
Use the backed-up database for cutover only after those checks pass. Do not
change schema or payload format as part of this migration. This makes cutover
recoverable and protects the user's inventory.

### V. Verify Behavioral Fidelity with Current Evidence

Use the latest stable Quarkus release officially compatible with Gradle 9.9.1,
and pin the same release for the Gradle plugin and platform BOM. Keep Java 21
as the minimum unless official release requirements mandate a higher minimum;
then use that minimum and update project documentation. Verify version-specific
APIs against current official Quarkus documentation. Run the existing tests,
targeted API and persistence checks, browser smoke tests, and a clean package
build; test the existing API, UI, discovery, startup-seeding, serialization,
transaction, and shutdown behavior. A build alone is not proof of runtime
compatibility.

## Target Technology Stack

| Component | Target Version | Notes |
|-----------|---------------|-------|
| JDK | 21 minimum unless officially required higher | Update the documented minimum only when the selected Quarkus release requires it. |
| Framework | Latest stable Quarkus compatible with Gradle 9.9.1 at implementation | Verify against official documentation; pin plugin and BOM to the same exact version. |
| Build Tool | Gradle 9.9.1 | Keep the checked-in wrapper unchanged. |
| Database | Existing H2 file database | Preserve `jdbc:h2:file:./homelab-data`, table schema, and JSON payloads. |

## Additional Constraints

- Keep the browser UI and the `/api/entities`, `/api/migration-plans`, and
  `/api/discovery` contracts intact.
- Preserve discovery's explicit interface-scope confirmation, mDNS-only
  behavior, bounded lookup, warnings, user-approved changes, and all-or-nothing
  apply transaction.
- Preserve conditional demo seeding: seed only when the entity repository is
  empty.
- Add only dependencies required by the approved Quarkus runtime; do not add
  unrelated third-party dependencies.
- If an implementation requires a breaking contract or schema change, an
  unapproved deletion, or an undecided major design choice, stop and escalate
  before proceeding.

## Development Workflow and Quality Gates

1. Establish baseline behavior for all three API surfaces, JSON compatibility,
   startup seeding, discovery transaction rollback, browser workflows, and
   shutdown authorization before changing runtime adapters.
2. Replace Spring-specific runtime wiring with native Quarkus facilities while
   retaining business logic and the module structure. Test each adapter
   against the frozen behavior and wire contracts.
3. Before H2 cutover, verify a backup and test only a working copy. Verify
   startup, writes, restart, and reads before directing the application at the
   cutover copy.
4. Run `./gradlew test`, the browser smoke suite, the runnable package/build
   task, and runtime probes for the preserved API and protected shutdown
   operation. Record exact commands, outcomes, and any remaining blockers.
5. Update README run/package/database/shutdown instructions only as required
   by changed public operation. Do not expand scope into CI, infrastructure,
   Docker, or unrelated cleanup.

## Governance

This constitution governs migration work and supplements repository
instructions; stricter user-approved safety constraints take precedence.
Amendments require a written rationale, review by the teamlead and affected
owners, a semantic version increment, and propagation to dependent plans or
specifications when their requirements change. MAJOR denotes an incompatible
principle change; MINOR adds or materially expands guidance; PATCH clarifies
without changing meaning. Every implementation plan MUST include a
constitution-compliance check. Reviewers MUST verify contract preservation,
security, H2 backup evidence, test evidence, and scope compliance; any
unresolved major choice or unauthorized breaking change is a FAIL.

**Version**: 1.0.0 | **Ratified**: 2026-12-01 | **Last Amended**: 2026-12-01

## Upstream Artifacts Consumed

- `AGENTS.md` — repository security, compatibility, scope, testing, and deletion rules.
- `README.md` and `MigrationPlanning.md` — existing application behavior and operating documentation.
- `specs/quarkus/migration-plan.md` — migration phases, decisions, safety gates, and acceptance checks.
- `specs/quarkus/architecture_index.md`, `project-structure.md`, and `tech-stack.md` — target boundary, current modules, and version constraints.
- `specs/quarkus/data-model.md`, `wire_contracts.yaml`, `migration_boundary.yaml`, `unit_graph.yaml`, `shared_modules.yaml`, and `cross_unit_state.yaml` — persistence, compatibility, and ownership boundaries.
- `specs/quarkus/units/*/{behavior,bindings,unit_decomposition}.yaml` — unit-specific behaviors, bindings, and split constraints.
- `.github/modernize/rearchitecture/board.md` — current task sequencing; read-only.

## Evidence Mapping

- `migration-plan.md#Existing behavior to preserve`, `wire_contracts.yaml`, and
  unit behavior/binding specs → Principles I, III, IV, V and the quality gates.
- `migration_boundary.yaml#must_rewrite/copy_as_is`, `project-structure.md`,
  and `shared_modules.yaml` → Principle II.
- `data-model.md#Persisted tables/Serialization compatibility` →
  Principles I and IV.
- `migration-plan.md#Resolved migration decisions` → Principles III, IV, V.

## Template Synchronization

- `creating-implementation-plan/templates/plan-template.md` — Constitution
  Check section reviewed; no template change required.
- `feature-inventory/templates/spec-template.md` — existing required sections
  remain aligned; no template change required.
- `breaking-down-tasks/templates/tasks-template.md` — not present in the
  active skill directory; no task template changes made.

## Validation

- All constitution template placeholders replaced; no unresolved bracketed
  tokens remain.
- Version and ISO dates are consistent with the Sync Impact Report.
- Principles use testable MUST/MUST NOT requirements and preserve explicit
  user decisions.
- No source, build, CI, infrastructure, Docker, or project documentation files
  were modified.
