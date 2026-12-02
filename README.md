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
SHUTDOWN_ADMIN_PASSWORD='set-a-strong-password' ./gradlew :web:quarkusDev
```

Set `SHUTDOWN_ADMIN_USERNAME` to override the default `admin` username. The
password is read from `SHUTDOWN_ADMIN_PASSWORD`; it is never stored in the
repository. Open <http://localhost:8080>.

The `POST /actuator/shutdown` operation requires HTTP Basic authentication and
the `admin` role. Basic credentials are not encrypted by HTTP, so expose this
operation only over HTTPS (for example, behind a TLS-terminating reverse
proxy); do not expose the development server directly to an untrusted
network.
The first launch seeds a small example homelab. Data is stored in the local
`homelab-data.mv.db` H2 database and remains available across restarts.

## Build and test

```shell
./gradlew test
./gradlew :web:quarkusBuild
```

The runnable Quarkus application is under `web/build/`.

## Project layout

| Module | Responsibility |
| --- | --- |
| `domain` | Homelab entity model and repository port |
| `application` | Entity CRUD, normalization, and validation |
| `persistence` | H2/JDBC repository implementation |
| `web` | Spring Boot REST API and browser UI |

The REST API is rooted at `/api/entities` and supports `GET`, `POST`, `PUT
/{id}`, and `DELETE /{id}`. Entity links are stored by ID; deleting an entity
also removes links pointing to it. VLAN IDs are limited to 1–4094. Network
entities represent segments and store one or more subnets as CIDR prefixes or
IPv4 address/netmask pairs.

## Dynamic discovery

Use **Discovery** to inspect mDNS/DNS-SD advertisements on a selected active
local interface. The application displays the observed interface address and
subnet, plus any unique configured network-segment match. A VLAN ID is shown
only when it is configured; it is not inferred from an address or subnet.

Discovery results show their advertised host/service details and suggested
inventory matches. Review each finding and explicitly choose to create, update,
ignore, or defer it. Updates add observed identifiers while preserving existing
inventory fields unless a name or VLAN change is explicitly selected. Discovery
does not apply network configuration and does not scan address ranges.

The discovery method catalog also lists DHCP lease data, ARP/neighbor
information, SSDP/UPnP, local DNS, and reachability checks as unavailable
candidates. Only mDNS is supported in this release. Discovery options and
results are available through `/api/discovery/methods`,
`/api/discovery/interfaces`, `POST /api/discovery/runs`, and
`POST /api/discovery/apply`.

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
