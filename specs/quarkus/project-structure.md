# Project Structure

## Classification

Full-stack local application: one JVM backend serves a static browser UI and
REST APIs. The only runnable application module is `web`; the other Gradle
modules provide domain, application, and persistence code.

## Modules and layers

| Module | Main-source files | Layer / responsibility |
| --- | ---: | --- |
| `domain` | 4 | Kotlin domain records, enums, and repository ports |
| `application` | 5 | Kotlin use cases, validation, discovery orchestration, and subnet logic |
| `persistence` | 5 | Java H2/JDBC repositories, schema, and Jackson deserializers |
| `web` | 9 | Spring Boot entry point, REST controllers, exception handling, CDI-like bean setup, and mDNS provider |

There are 10 test source files: 4 in `application` and 6 in `web`. The web
module contains four static UI assets: `index.html`, `app.js`,
`migration.js`, and `styles.css`.

## Runtime shape

`web/src/main/java/io/truthencode/homelab/web/HomelabApplication.java` is the Spring Boot
entry point. `DemoData.java` defines the application services and repositories
as Spring beans and seeds demo inventory on startup if the entity store is
empty. The `web` module depends on `domain`, `application`, and `persistence`.

The code follows a ports-and-adapters layout:

1. **Domain:** `LabEntity`, `MigrationPlan`, and repository interfaces.
2. **Application:** entity and migration-plan services, mDNS orchestration,
   input validation, and `NetworkSubnet`.
3. **Persistence:** JDBC adapters store JSON payloads in H2; `schema.sql`
   creates the two payload tables.
4. **Web/runtime:** Spring MVC controllers expose entity, migration-plan, and
   discovery APIs; static HTML/JavaScript provides the browser application.

## Functional areas and external entry points

- **Inventory/entity API:** list, retrieve, create, update, and delete
  `/api/entities`; inbound links are cleaned up on delete.
- **Migration planning API:** list, retrieve, create, update, refresh Current,
  and delete `/api/migration-plans`.
- **Network discovery API:** list methods/interfaces, run mDNS discovery, and
  apply reviewed findings at `/api/discovery`.
- **Browser UI:** one static page with overview, topology, inventory, network
  and VLAN, discovery, and migration-planning views.
- **Startup and management:** conditional demo-data seeding at startup and a
  configured Actuator shutdown endpoint.

## Configuration and runtime files

- `settings.gradle.kts`: includes `domain`, `application`, `persistence`,
  `web`, and the `build-logic` included build.
- `gradle/libs.versions.toml`: Kotlin, Spring Boot, dependency-management,
  Dokka, Playwright, and JmDNS versions/catalog aliases.
- `web/src/main/resources/application.properties`: H2 file datasource, SQL
  initialization, Jackson date output, server error messages, and Actuator
  shutdown exposure/access.
- `persistence/src/main/resources/schema.sql`: `lab_entities` and
  `migration_plans` tables, each storing an ID and JSON CLOB payload.
- `web/src/main/resources/static/`: browser UI resources served at `/`.

## Migration boundary observations

The domain and application modules are framework-independent. The smallest
runtime migration replaces Spring runtime wiring in `web`, Spring JDBC in
`persistence`, and the Spring-dependent build conventions on those modules.
The inventory and migration-plan JSON payload schema, service logic, and UI
content do not need a domain redesign. See `migration_boundary.yaml` for the
file-level implementation boundary.
