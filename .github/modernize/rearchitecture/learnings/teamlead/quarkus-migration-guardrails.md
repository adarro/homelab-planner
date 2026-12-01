# Quarkus Migration Guardrails

Use the existing Quarkus migration specifications to constrain implementation to runtime adapters and preserve frozen API, UI, and H2 payload contracts.

## What Happened
For homelab-planner task t1, the migration plan and unit specifications explicitly require a secure administrator shutdown action, unchanged H2 tables/payloads, and compatibility tests against a working copy of a verified backup. No repository constitution history or teamlead-specific prior learning existed.

## Takeaway
For this project, keep the current domain/application boundaries, require the same exact Quarkus version for the Gradle plugin and platform BOM after official compatibility verification, preserve the original H2 file until backup-copy validation succeeds, and do not hardcode shutdown credentials. Escalate an undecided identity integration that blocks implementation rather than weakening authorization.

## History
- 2026-12-01 (homelab-planner/t1): initial
