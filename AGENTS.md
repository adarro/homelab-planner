# AGENTS.md — Project Constitution

This document is the authoritative rulebook for all AI coding agents (including GitHub Copilot) and contributors working in this repository. All instructions here override default agent heuristics.

---

## 1. Prime Directives (Non-Negotiable)
- **Security First:** Never hardcode secrets, API keys, tokens, or PII. Sanitize and validate all external inputs at system boundaries.
- **Minimal, Focused Diffs:** Only modify files directly relevant to the requested task. Do not reformat unrelated files or perform unrequested "drive-by" refactoring.
- **Preserve Public Contracts:** Do not introduce breaking changes to public REST/GraphQL endpoints, shared schemas, or exported library signatures without explicit instruction.
- **No Unapproved Dependencies:** Do not add new third-party dependencies (in Gradle/Maven or `package.json`) without asking first.

---

## 2. Build, Test & Verification Commands
Before marking any task complete, verify changes using the project's standard toolchains:

- **JVM (Java / Kotlin):**
  - Build & Unit Tests: `./gradlew test` (or `mvn test`)
  - Code Formatting / Linting: `./gradlew check` (e.g., ktlint, Spotless, Checkstyle)
- **Frontend / Node (TypeScript / JavaScript):**
  - Typecheck: `npm run typecheck` (or `npx tsc --noEmit`)
  - Lint & Format: `npm run lint`
  - Unit Tests: `npm test`

---

## 3. Language & Stack Standards

### Java & Kotlin
- **Null Safety:** Prefer Kotlin's non-nullable types (`val`, `String`) and avoid `!!` unless strictly justified. In Java, annotate nullable boundaries (`@Nullable` / `@NonNull`) or return `Optional`.
- **Immutability:** Default to immutable data structures (`val`, `data class`, Java `record`, `List.of()`).
- **Concurrency:** Use structured concurrency (Kotlin Coroutines) or standard executors rather than unmanaged threads.
- **Error Handling:** Use domain-specific exceptions or sealed result types. Never catch generic `Exception`/`Throwable` without logging or rethrowing.

### TypeScript & JavaScript
- **Strict Typing:** Maintain strict TypeScript (`strict: true`). Never use `any`; use `unknown` with type guards when types are uncertain.
- **Modern Syntax:** Use ES modules (`import`/`export`), `const` by default, and `async`/`await` over raw promise chains.
- **Shared Contracts:** Keep API request/response types aligned with backend DTOs (prefer generated OpenAPI/GraphQL types if configured).

---

## 4. Architecture & Code Organization
- **Separation of Concerns:** Keep business logic decoupled from framework controllers, HTTP transport, and UI components.
- **Dependency Injection:** Inject dependencies via constructors rather than static singletons or service locators.
- **Configuration:** Read environment-specific values from typed configuration properties rather than scattered `System.getenv()` or `process.env` calls.

---

## 5. Testing Requirements
- **Regression Tests Required:** Every bug fix must include a failing test that reproduces the issue and passes with the fix.
- **Test Naming & Clarity:** Name tests clearly after the behavior and expected outcome (e.g., ``fun `returns 404 when user ID does not exist`()`` or `it('rejects expired tokens')`).
- **Deterministic Tests:** Avoid real network calls, live clocks, or sleep statements in unit tests; use mocks, fakes, or injected clocks.

---

## 6. Agent Autonomy & Safety Guardrails
- **Allowed Autonomously:**
  - Reading repository files, logs, and build configurations.
  - Creating or editing source code, unit tests, and documentation.
  - Running local builds, linters, typecheckers, and unit test suites.
- **Requires Explicit Confirmation:**
  - Deleting files or directories
    -  Exception: transient temporary project build directories such as Gradle's `build/`, Maven's `out/`.
  - Modifying CI/CD pipelines (`.github/workflows/`, `Jenkinsfile`, `.circleci/`), Dockerfiles, or infrastructure-as-code.
  - Creating or altering database schema migrations.
  - Running destructive git commands (`git reset --hard`, `git push --force`) or publishing packages/artifacts.

---

## 7. Documentation Sync
- Update relevant `README.md` files, API docs, or inline KDoc/JSDoc comments whenever public behavior, CLI flags, or environment variables change.

---

## 8. Versioning
- Use Sementic versionning
- Maintain a `Changelog.md` when versions are detected

