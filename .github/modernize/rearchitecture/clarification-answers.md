---
schema: clarification-answers/v1
status: submitted
generated_at: "2026-12-01T21:38:20.967Z"
scope: [frontend, backend, generic]
questions_file: clarification-questions.json
---

# Rearchitecture Clarification Answers

## 🖥️ Frontend

- **F1** Which frontend framework and major version should remain in use? Confirm that the existing UI framework/version should be retained, or specify a target framework and version.
  - answer: Preserve the current UI framework and version; no frontend rewrite
  - source: user
- **F2** Which component/UI library should the target UI use? Confirm retaining the current library or specify another library and version.
  - answer: Preserve the current component library
  - source: user
- **F3** Provide screenshot/recording file paths or staging URLs for the existing screens, or state that no visual recreation is in scope because the existing UI will remain unchanged.
  - answer: UI will remain unchanged for this part.
  - source: user
- **F4** What design system, token source, or visual-preservation rule applies? For example, identify an existing tokens file/Storybook/Figma source, or confirm that current visuals must match pixel-by-pixel.
  - answer: Preserve existing styling; no visual redesign
  - source: user
- **F5** Which accessibility standard should the UI target?
  - answer: WCAG 2.1 AA
  - source: user
- **F6** Which browser/runtime versions must remain supported?
  - answer: modern evergreen (Chrome, Firefox, Safari, Edge — latest 2 major versions)
  - source: user
- **F7** What responsive layout strategy should be preserved or targeted?
  - answer: Preserve current responsive behavior and breakpoints
  - source: user
- **F8** Which locales are in scope for the UI?
  - answer: preserve current locales; keep existing i18n library if present
  - source: user
- **F9** What client-side state-management approach should the UI use?
  - answer: preserve existing pattern if identifiable; otherwise recommend minimal (component state + server-state library)
  - source: user
- **F10** Which routing strategy should the UI use while preserving existing browser URLs?
  - answer: use the de-facto router for the chosen target framework
  - source: user

## ⚙️ Backend

- **B1** Confirm the target backend framework and version-selection policy. Is the target the latest stable Quarkus release officially compatible with Gradle 9.9.1, with the exact release selected and pinned using current official documentation at implementation time?
  - answer: Latest stable Quarkus officially compatible with Gradle 9.9.1; select exact release from current official sources
  - source: user
- **B2** What API contract preservation policy applies to the migration?
  - answer: must preserve
  - source: user
- **B3** Confirm the H2 cutover approach, including how the existing database will be protected and verified.
  - answer: in-place: preserve existing H2 schema/payloads; verify a backup and working copy before cutover
  - source: user
- **B4** Which authentication/identity integration should protect the administrator-only shutdown operation? The required policy is authenticated administrator access, no hardcoded credentials, 401 for unauthenticated callers and 403 for authenticated non-admins; resolve the provider choice before implementation.
  - answer: preserve existing auth mechanism; detect from codebase
  - source: user
- **B5** What latency, throughput, or availability targets must the Quarkus migration meet?
  - answer: match current production baseline; no regression
  - source: default applied

## 📋 General

- **G1** What outcome defines successful completion of the migration?
  - answer: Smallest coherent Quarkus migration passes the targeted tests/build and preserves the existing API, UI, H2 schema/payload, and discovery contracts; protected administrator shutdown and verified H2 backup/cutover requirements are met.
  - source: user
- **G2** Which areas must remain untouched or require approval before changes?
  - answer: No CI, infrastructure, or Docker changes; no file deletions without approval; do not make breaking API or persisted-data/schema changes; stop and report if an undecided major design choice is required.
  - source: user
- **G3** Which existing tests/build checks must pass, and may any existing tests be replaced?
  - answer: partial: targeted tests/build must pass; fix failures
  - source: user
- **G4** The assessment classifies this as a rewrite, while the upstream constitution records an in-place UPGRADE. Confirm where the implementation should go.
  - answer: in-place
  - source: user
- **G5** Confirm or add any additional requirements, exclusions, dependencies, compliance rules, or operational constraints beyond those listed above.
  - answer: Select the latest stable Quarkus release compatible with Gradle 9.9.1 and change the Java minimum only if officially required; verify implementation against current official docs/APIs; create the required branch; return concise evidence for changed files, exact versions, security/H2 decisions, validation, and blockers.
  - source: user
