# Spring Boot to Quarkus Migration Plan

## Goal and scope

Move the runnable `web` application from Spring Boot to Quarkus while retaining
the current browser UI, REST contracts, business behavior, and local H2 data.
Keep the existing `domain`, `application`, `persistence`, and `web` module
boundaries initially; verify Quarkus bean discovery and build augmentation with
that layout before considering any module consolidation.

Target the latest stable Quarkus platform available when implementation
begins, pinning one version for both the Gradle plugin and platform BOM so all
extensions remain aligned. Keep the Gradle wrapper at 9.9.1. Current Quarkus
compatibility documentation lists Gradle 9.6 as its minimum, so the existing
wrapper meets that requirement; re-check the selected release's compatibility
before implementation.

Set the Java toolchain/release to the selected Quarkus release's minimum
supported JDK and update the documented project minimum if that is higher than
21. Current Quarkus documentation lists Java 21 as the minimum and Java 25 as
the recommended version, so Java 21 remains a valid minimum unless the latest
stable release changes that requirement. Start in JVM mode; native-image
support is not an acceptance requirement and should be assessed separately
because the app uses JmDNS, reflection-based JSON deserialization, and local
network interfaces.

The recommended implementation uses native Quarkus REST/Jakarta REST,
CDI, Jackson, and JDBC rather than retaining Spring annotations through a
compatibility layer. The Quarkus Spring Web guide documents annotation
compatibility but has no direct equivalents for `@RestControllerAdvice`,
`@ResponseStatus`, and `@ExceptionHandler`; the API error mapping therefore
needs an explicit Jakarta REST exception mapper.

## Existing behavior to preserve

- Serve the single-page browser UI and its existing API paths.
- Preserve `/api/entities`, `/api/migration-plans`, and `/api/discovery`
  request/response shapes, HTTP methods, status codes, and
  `{"message":"..."}` error responses.
- Retain the administrative shutdown operation, but require authentication
  and an administrator role. Unauthenticated requests must receive HTTP 401;
  authenticated users without the administrator role must receive HTTP 403.
  Provision authentication through runtime configuration/identity integration;
  do not hardcode credentials or expose an unrestricted shutdown operation.
- Keep entity CRUD normalization and validation, including VLAN, subnet,
  identifier, pricing, and relationship rules. Deleting an entity also removes
  inbound `linksTo` references.
- Keep migration-plan Current snapshots independent of live inventory,
  Target editing, refresh behavior, readiness checks, and deletion isolation.
- Keep discovery restricted to a selected interface after explicit scope
  confirmation; preserve mDNS-only support, bounded service lookup, warnings,
  match ambiguity, user-approved apply actions, and the apply transaction's
  all-or-nothing behavior.
- Preserve custom JSON compatibility for legacy string-valued identifiers and
  pricing links, ISO date/time output, and unknown-property handling.
- Retain the `lab_entities` and `migration_plans` tables and JSON payload
  representation. Do not introduce ORM entities or change the schema as part
  of this framework migration.
- Retain startup demo seeding only when the entity repository is empty.
- Preserve the local H2 file URL (`jdbc:h2:file:./homelab-data`) after a
  compatibility check and backup procedure are established.

## Target shape

| Existing concern | Quarkus migration direction |
| --- | --- |
| Spring Boot web application | Quarkus Gradle application plugin in the `web` module |
| Spring MVC controllers | Quarkus REST resources using Jakarta REST |
| Spring component/configuration beans | CDI beans and an application startup observer |
| `JdbcTemplate` repositories | JDBC through the Quarkus datasource; keep repository ports and SQL semantics |
| Spring Jackson `@Configuration` | Quarkus Jackson customizer registering the existing deserializers |
| `@RestControllerAdvice` | Jakarta REST `ExceptionMapper` implementations returning the existing `ApiError` shape |
| Spring transaction on discovery apply | Quarkus transaction boundary covering the complete apply operation |
| Spring properties and Actuator | Quarkus configuration; implement the shutdown operation with administrator authorization |
| Spring static-resource convention | Keep the current HTML/JS/CSS content and serve it from the Quarkus-supported static-resource location |

Candidate Quarkus extensions are `quarkus-rest`, `quarkus-rest-jackson`,
`quarkus-kotlin`, `quarkus-jdbc-h2`, and Quarkus security integration; include
transaction support needed for the discovery apply boundary. Confirm the exact
extension names and versions against the selected Quarkus platform during
implementation.

## Phases and gates

### 0. Freeze the current contract

1. Run the existing unit, API, serialization, and browser-smoke tests and keep
   the results as the source baseline.
2. Record representative JSON and HTTP outcomes for success, validation
   failure, missing IDs, unavailable discovery, and invalid multi-decision
   apply rollback.
3. Back up the H2 file before any target application is pointed at it. Verify
   the Quarkus-selected H2 driver can open a copy of the current file.
4. Capture current shutdown endpoint behavior for the baseline, then verify
   the target requires administrator authorization.

**Gate:** baseline evidence covers all three REST surfaces, JSON compatibility,
startup seed behavior, browser smoke flows, and transaction rollback.

### 1. Convert the Gradle runtime

1. Replace the Spring Boot application plugin/dependencies in `web` with the
   Quarkus Gradle plugin and platform BOM.
2. Keep the Gradle wrapper at 9.9.1. Set the Java toolchain/release to the
   minimum required by the selected Quarkus release; update the project's
   documented minimum when it changes.
3. Add the Quarkus REST, Jackson, Kotlin, JDBC/H2, and transaction extensions
   needed by the selected design.
4. Confirm Quarkus augmentation discovers CDI beans in the existing
   `persistence` project dependency. If not, prefer an explicit bean archive
   or a narrowly scoped module adjustment over broad domain/application
   refactoring.

**Gate:** clean Gradle build and Quarkus startup with the four project modules.

### 2. Replace framework adapters

1. Convert the three controllers into native Quarkus REST resources while
   keeping their route/method/request/response contracts.
2. Register repositories and services with CDI constructor injection.
3. Replace both `JdbcTemplate` implementations with JDBC operations that keep
   SQL, ordering, upsert behavior, not-found behavior, and JSON payloads.
4. Register the two existing custom Jackson deserializers through Quarkus's
   Jackson customization mechanism; verify legacy payload handling and
   timestamp formatting.
5. Replace Spring exception handling with explicit exception mappers and keep
   each current HTTP status and `ApiError.message`.
6. Move demo-data seeding to a Quarkus startup lifecycle hook and retain the
   empty-repository guard.
7. Implement the retained shutdown operation with an authenticated
   administrator-role check. Keep its credentials/identity configuration
   external to source control; verify unauthenticated and non-admin requests
   cannot initiate shutdown.
8. Keep the mDNS provider's interface selection, lookup limits, warning
   behavior, and resource cleanup. Only replace Spring bean wiring.

**Gate:** API contract tests, JSON compatibility tests, and the invalid-apply
rollback test pass against the Quarkus runtime.

### 3. Translate runtime configuration and static assets

1. Translate the H2 file URL, credentials, SQL initialization, Jackson date
   format, and server error settings into Quarkus configuration.
2. Preserve execution of `schema.sql` before repository use without changing
   either table or payload format.
3. Serve `index.html`, `app.js`, `migration.js`, and `styles.css` at their
   current browser URLs. Do not change frontend behavior or API paths as part
   of this work.
4. Back up the current H2 database before cutover. Use a separate working
   copy of that backup for compatibility tests; verify startup,
   write/restart/read persistence, and only then use the backed-up database
   for cutover. Do not test against or overwrite the sole original data file.

**Gate:** the UI loads, all browser flows can reach the migrated APIs, and
existing database content remains readable after a controlled restart.

### 4. Verification and cutover

1. Port the Spring integration tests to Quarkus HTTP/integration tests; keep
   service unit tests where they remain framework-independent.
2. Run `./gradlew test`, the browser smoke suite, and the runnable Quarkus
   package task. Keep tests deterministic by using fakes for mDNS and an
   isolated H2 database.
3. Verify there are no Spring runtime dependencies or Spring component
   annotations on the Quarkus application path. Dormant Spring build
   conventions may remain temporarily if no target module applies them.
4. Document the Quarkus launch command, package output, database location, and
   protected administrative shutdown action before replacing the existing run
   instructions.

**Gate:** all acceptance checks below pass; the existing H2 database is
backed up and the target application starts, serves the UI/API, and persists
updates across restarts.

## Acceptance checks

- Every existing REST route returns the same method-specific status and JSON
  contract, including 201 create, 204 delete, 400 validation, 404 missing
  records, and 503 discovery-unavailable responses.
- API errors retain the `message` field and current exception text.
- Entity validation/normalization and delete-link cleanup match unit tests.
- Migration Current snapshots remain stable after live inventory edits;
  invalid Ready plans and missing Target references remain rejected.
- Discovery requires scope confirmation, only accepts supported methods,
  surfaces partial/no-result warnings, and does not change inventory before
  confirmation.
- A batch containing an invalid discovery apply decision rolls back earlier
  changes in the same request.
- Legacy JSON string forms for identifiers and pricing links still deserialize;
  current object forms round-trip with the same enum and date/time values.
- Startup seeds demo data only when the entity table is empty.
- The shutdown operation rejects unauthenticated requests with HTTP 401 and
  authenticated non-admin requests with HTTP 403; only an authorized admin
  can initiate shutdown.
- Existing local H2 content can be read and updated after restart using the
  target runtime.
- The browser smoke flows for discovery and migration planning pass against the
  Quarkus server.

## Resolved migration decisions

1. **Shutdown operation:** retain it as an authenticated administrative
   action. Preserve `POST /actuator/shutdown` unless Quarkus requires a
   different route; require an authenticated principal with the administrator
   role and return 401/403 for unauthorized callers. Provision credentials or
   identity configuration outside source control.
2. **H2 cutover:** perform compatibility and persistence checks on a working
   copy of a backup. Use the backed-up database for cutover only after those
   checks pass; keep the original untouched until the migrated application is
   verified.
3. **Quarkus and Java versions:** use the latest stable Quarkus release
   available when implementation starts, aligned through its platform BOM.
   Keep Gradle at 9.9.1. Set the Java toolchain and documented minimum to the
   minimum required by that Quarkus release; current documentation indicates
   Java 21 minimum and Java 25 recommended. Re-check release-specific
   requirements before pinning versions.

## Documentation references

- [Quarkus Spring Web compatibility guide](https://quarkus.io/guides/spring-web) — annotation support and migration limits.
- [Quarkus Kotlin guide](https://quarkus.io/guides/kotlin) — Kotlin build configuration and extensions.
- [Quarkus datasource guide](https://quarkus.io/guides/datasource) — JDBC datasource and H2 extension configuration.
- [Quarkus security guide](https://quarkus.io/guides/security) — authentication and role-based authorization for the shutdown action.

