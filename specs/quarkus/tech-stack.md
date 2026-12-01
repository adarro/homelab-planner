# Existing Technology Stack

This file records the current application only; target framework choices are
in `migration-plan.md`.

## Languages and runtime

- Java 21 toolchain, required by the project.
- Kotlin 2.4.21 with Kotlin/JVM and Spring compiler plugins.
- Gradle 9.9.1 wrapper; build logic is a separate included Gradle build.
- Browser client: vanilla JavaScript, HTML, and CSS; no Node/package manifest
  was found.

## Frameworks and libraries

| Technology | Version / source | Use |
| --- | --- | --- |
| Spring Boot | 3.5.7 | Runnable web application, MVC, JDBC and Actuator starters |
| Spring Dependency Management | 1.1.7 | Gradle dependency management plugin |
| Kotlin | 2.4.21 | Domain and application modules |
| H2 | Managed by Spring Boot BOM; not pinned in the version catalog | File-backed relational store |
| JmDNS | 3.6.1 | Local mDNS/DNS-SD service discovery |
| Playwright Java | 1.65.1 | Browser smoke tests |
| Dokka | 2.0.0 | Kotlin/Java documentation tasks |
| Jackson Kotlin module | Managed by Spring Boot BOM | JSON serialization/deserialization |

Spring Web, Spring JDBC, Spring Context, Spring Boot Actuator, and Spring Boot
test dependencies are supplied through the Spring Boot dependency platform.
The project does not use Spring Data JPA or ORM entity mappings.

## Build and tests

- `domain` and `application` use Kotlin/JVM convention plugins.
- `persistence` uses Java conventions plus Spring Context/JDBC and H2.
- `web` applies the Spring Boot convention plugin, web/JDBC/Actuator starters,
  JmDNS, and H2.
- Unit/integration tests use JUnit Platform and Spring Boot Test.
- Browser smoke tests use Playwright Chromium and are separated into the
  `:web:smokeTest` Gradle task.
- The application package is the Spring Boot executable JAR configured as
  `homelab-planner.jar`.

## Runtime configuration

`web/src/main/resources/application.properties` names the app
`homelab-planner`, uses `jdbc:h2:file:./homelab-data`, initializes SQL on
startup, writes dates as strings, includes exception messages in server
errors, and exposes the Actuator shutdown endpoint with unrestricted endpoint
access in the current Spring application. The target plan changes this to an
authenticated administrator action; see `migration-plan.md`.

