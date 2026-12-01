# Homelab Planner

A local-first homelab inventory and topology planner for hardware, software,
services, and network segments. Add, edit, and remove entities; track whether
they are owned or still need to be purchased; record VLAN/IP/access requirements;
and map their relationships across network, hardware, software, and service layers.

## Requirements

- JDK 21
- Gradle 9.9.1 (the checked-in wrapper downloads the matching Gradle distribution)

## Run

From the project root:

```shell
./gradlew :web:bootRun
```

On Windows, use `.\gradlew.bat :web:bootRun`. Open <http://localhost:8080>.
The first launch seeds a small example homelab. Data is stored in the local
`homelab-data.mv.db` H2 database and remains available across restarts.

## Build and test

```shell
./gradlew test
./gradlew :web:bootJar
```

The runnable application is `web/build/libs/homelab-planner.jar`.

## Project layout

| Module | Responsibility |
| --- | --- |
| `domain` | Homelab entity model and repository port |
| `application` | Entity CRUD, normalization, and validation |
| `persistence` | H2/JDBC repository implementation |
| `web` | Spring Boot REST API and browser UI |

The REST API is rooted at `/api/entities` and supports `GET`, `POST`, `PUT
/{id}`, and `DELETE /{id}`. Entity links are stored by ID; deleting an entity
also removes links pointing to it. VLAN IDs are limited to 1–4094.

## Migration planning

Use **Migration Planning** in the sidebar to create a plan with a point-in-time
Current inventory snapshot and a separate Target environment. Copy Current to
Target as a starting point or add proposed devices, services, and networks.
Record Keep, Move, Replace, or Retire decisions, track planned retirement dates
and notes, and review Target items marked To purchase. A plan can be marked
Ready only after all Current items have valid dispositions and Target
references. Ready is a planning status; it does not apply changes to the live
network.

Migration plans are stored separately from inventory. Re-capturing Current is
an explicit action that replaces the snapshot and returns the plan to Draft.
The API is rooted at `/api/migration-plans` and supports plan list/create,
read/update/delete, and `POST /{id}/refresh-current`.

## Browser smoke tests

Run `./gradlew :web:smokeTest` to install the matching Playwright Chromium
build when needed and exercise plan creation, Target seeding, and retirement
tracking in a headless browser. The smoke test uses an in-memory database.
Regular `./gradlew test` excludes browser smoke tests and does not require
Chromium.
