## [t1] Establish Quarkus migration guardrails
- Codebase/domain discoveries: The Quarkus specs describe a narrowly scoped in-place runtime migration; the API, UI, H2 payload schema, startup seeding, discovery transaction, and shutdown security are explicit compatibility concerns.
- Wrong assumptions and corrections: No constitution history, teamlead log/inbox, context/decisions file, or project topology artifact existed; the board is read-only and records later architecture/design phases.
- Debugging dead-ends and what actually worked: No task-breakdown template was installed in the active skill directory, so its absence is recorded rather than guessed.
- Techniques/patterns worth reusing for future tasks: Treat `specs/quarkus/migration_boundary.yaml` and `wire_contracts.yaml` as controlling migration scope/compatibility evidence; require H2 backup-copy verification before cutover.
- Learnings consumed: []
