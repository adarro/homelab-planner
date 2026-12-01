# Quarkus Migration Architecture Index

Source framework: Spring Boot 3.5.7. Target framework: Quarkus (exact platform
version is selected during implementation). Artifact paths are relative to
`specs/quarkus/`.

## Implementation Guide

**This index is not the full contract. Do not implement from this file alone;
follow the artifact paths below.**

### Global artifacts

- `unit_graph.yaml`
  - Who reads: all implementation workers.
  - Use for: externally triggerable units, source anchors, shared modules, and
    cross-unit call relationships.
  - How to consume: locate the assigned unit and follow only its anchors,
    dynamic entrypoints, dependencies, and shared references.
- `migration_boundary.yaml`
  - Who reads: all implementation workers.
  - Use for: target runtime reachability and implementation scope.
  - How to consume: implement `must_rewrite`; leave `copy_as_is` unchanged
    except for required resource relocation; source anchors are not rewrite
    targets.
- `wire_contracts.yaml`
  - Who reads: workers changing HTTP, JSON, or management behavior.
  - Use for: current method/path/status/payload contracts and target forms.
  - How to consume: filter by the assigned unit. Contracts marked `frozen`
    must retain their external shape.
- `shared_modules.yaml`
  - Who reads: workers whose unit has `shared_refs`.
  - Use for: shared model/service/repository/bootstrap behavior.
  - How to consume: filter `used_by_units` and honor each unit's
    `shared_refs[].used_fields` subset.
- `cross_unit_state.yaml`
  - Who reads: all implementation workers.
  - Use for: implicit state transfers.
  - How to consume: filter flows where `writer.unit` or `reader.unit` matches
    the assigned unit. The current inventory/plan persistence is explicit
    repository state, not an implicit flow.
- `migration-plan.md`
  - Who reads: implementation lead and all workers.
  - Use for: phased migration, verification gates, and decisions to close.

No seam artifact is present: the requested target is a Quarkus application,
not a partial Spring/Quarkus split, and no user-declared frozen cut was found.

### Unit: `entity-api`

- External trigger: REST operations on `/api/entities`.
- Must read:
  - `units/entity-api/behavior.yaml` — normalization, validation, delete
    cleanup, and error behavior.
  - `units/entity-api/bindings.yaml` — Spring controller wiring, JSON, and
    datasource bindings to replace.
  - `units/entity-api/unit_decomposition.yaml` — advisory split candidates
    only.
- Relevant global rows: `wire_contracts.yaml` rows for `entity-api`;
  `shared_modules.yaml` rows where `used_by_units` includes `entity-api`;
  `cross_unit_state.yaml` rows touching `entity-api`.
- Before DONE report: artifact paths read, preserved behaviors/contracts,
  unresolved decisions, and API/build/runtime test evidence.

### Unit: `migration-plan-api`

- External trigger: REST operations on `/api/migration-plans`.
- Must read:
  - `units/migration-plan-api/behavior.yaml` — snapshot, readiness, Target
    validation, refresh, and delete behavior.
  - `units/migration-plan-api/bindings.yaml` — controller, JDBC, JSON, and
    datasource bindings.
  - `units/migration-plan-api/unit_decomposition.yaml` — advisory split
    candidates only.
- Relevant global rows: `wire_contracts.yaml` rows for `migration-plan-api`;
  `shared_modules.yaml` rows where `used_by_units` includes
  `migration-plan-api`; `cross_unit_state.yaml` rows touching
  `migration-plan-api`.
- Before DONE report: artifact paths read, preserved behaviors/contracts,
  unresolved decisions, and API/build/runtime test evidence.

### Unit: `discovery-api`

- External trigger: REST operations on `/api/discovery`.
- Must read:
  - `units/discovery-api/behavior.yaml` — scope confirmation, mDNS behavior,
    matching, warnings, apply decisions, and transaction boundary.
  - `units/discovery-api/bindings.yaml` — REST/DI/Jackson/datasource wiring.
  - `units/discovery-api/unit_decomposition.yaml` — advisory split candidates
    only; `commit: false` is binding.
- Relevant global rows: `wire_contracts.yaml` rows for `discovery-api`;
  `shared_modules.yaml` rows where `used_by_units` includes `discovery-api`;
  `cross_unit_state.yaml` rows touching `discovery-api`.
- Before DONE report: artifact paths read, preserved behaviors/contracts,
  unresolved decisions, rollback evidence, and fake-provider/runtime evidence.

### Unit: `application-startup`

- External trigger: application startup.
- Must read:
  - `units/application-startup/behavior.yaml` — schema initialization and
    conditional demo seeding.
  - `units/application-startup/bindings.yaml` — Spring startup runner and
    datasource configuration to replace.
  - `units/application-startup/unit_decomposition.yaml` — advisory split
    candidates only.
- Relevant global rows: shared bootstrap/repository/model rows in
  `shared_modules.yaml`; datasource details in `migration-plan.md`.
- Before DONE report: artifact paths read, seeding behavior preserved, and
  clean-start/restart evidence.

### Unit: `actuator-shutdown`

- External trigger: configured `POST /actuator/shutdown`.
- Must read:
  - `units/actuator-shutdown/behavior.yaml` — current shutdown trigger.
  - `units/actuator-shutdown/bindings.yaml` — Spring Actuator exposure/access
    configuration and target decision.
  - `units/actuator-shutdown/unit_decomposition.yaml` — advisory split
    candidates only.
- Relevant global rows: `wire_contracts.yaml` row for `actuator-shutdown`;
  the administrator authorization requirement in `migration-plan.md`.
- Before DONE report: captured current status/body, authorization evidence for
  unauthenticated/non-admin/admin callers, and protected endpoint verification.

### Unit: `homelab-ui`

- External trigger: browser page `/`.
- Must read:
  - `units/homelab-ui/behavior.yaml` — served page and UI-to-API workflows.
  - `units/homelab-ui/bindings.yaml` — static-resource convention and API
    paths.
  - `units/homelab-ui/unit_decomposition.yaml` — advisory split candidates
    only.
- Relevant global rows: `unit_graph.yaml` dependencies on the entity,
  migration-plan, and discovery APIs; their matching `wire_contracts.yaml`
  rows.
- Before DONE report: artifact paths read, unchanged browser URLs/selectors,
  and browser smoke evidence against the Quarkus runtime.
