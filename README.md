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
