# Existing Data Model

The application has no JPA/Hibernate entities. Persistence is two H2 tables
whose `payload` column stores a JSON representation of the Kotlin data
records. The migration target must preserve these records and existing
payloads.

## Persisted tables

| Table | Columns | Source |
| --- | --- | --- |
| `lab_entities` | `id varchar(36)` primary key; `payload clob not null` | `persistence/src/main/resources/schema.sql:1` |
| `migration_plans` | `id varchar(36)` primary key; `payload clob not null` | `persistence/src/main/resources/schema.sql:6` |

Both repositories order list results by `id`, select by the primary-key ID,
and upsert with H2 `MERGE ... KEY (id)`. No relational foreign-key
relationships are declared; relationships are stored inside JSON payloads.

## Key records

### `LabEntity`

Defined in `domain/src/main/kotlin/io/truthencode/homelab/domain/LabEntity.kt:133`.

| Field | Type | Notes |
| --- | --- | --- |
| `id` | `String` | Defaults to a UUID string |
| `name` | `String` | Required by application validation |
| `type` | `EntityType` | `HARDWARE`, `SOFTWARE`, `SERVICE`, or `NETWORK` |
| `role` | `String` | Required by application validation |
| `acquisitionState` | `AcquisitionState` | `OWNED` or `TO_PURCHASE` |
| `implementationState` | `ImplementationState` | `NOT_IMPLEMENTED`, `IN_USE`, or `RETIRED` |
| `description` | `String` | Defaults to empty |
| `vlan` | `Int?` | Optional; validated to 1–4094 |
| `requiredNetworkAccess` | `List<String>` | Access requirements |
| `linksTo` | `List<String>` | IDs of related entities; no self-link or missing target |
| `identifiers` | `List<Identifiers>` | Typed identifier, optional name, optional port |
| `pricingLinks` | `List<PricingLink>` | URL, optional title, optional non-negative price |
| `subnets` | `List<String>` | Network prefixes or IPv4 address/netmask values |

`LabEntityInput` has the same user-editable fields except for `id`.
`Identifiers` stores `id: IdType`, `name: String?`, and `port: Int?`.
`IdType.SERIAL_NUMBER` represents an opaque, non-empty vendor- or
product-specific entity identifier. mDNS TXT properties named `serial`,
`serialNo`, or `serialNumber` (case- and separator-insensitive) are imported
as serial-number identifiers when present.
`PricingLink` stores `url: String`, `title: String?`, and `price:
BigDecimal?`.

### `MigrationPlan`

Defined in `domain/src/main/kotlin/io/truthencode/homelab/domain/MigrationPlan.kt:27`.

| Field | Type | Notes |
| --- | --- | --- |
| `id` | `String` | Defaults to UUID string |
| `name` | `String` | Required after trim |
| `description` | `String` | Optional, max 1000 characters on update |
| `capturedAt` | `Instant` | Current snapshot capture time |
| `currentEntities` | `List<LabEntity>` | Plan-owned baseline snapshot |
| `targetEntities` | `List<LabEntity>` | Proposed environment |
| `decisions` | `List<MigrationDecision>` | Per-Current-entity disposition/mapping |
| `status` | `MigrationStatus` | `DRAFT` or `READY` |
| `readinessIssues` | `List<String>` | Derived validation issues returned to clients |

`MigrationDecision` stores `currentEntityId`, nullable
`MigrationDisposition` (`KEEP`, `MOVE`, `REPLACE`, `RETIRE`), one or more
`targetEntityIds`, `retirementNotes`, and nullable `plannedRetirementDate`.

## Relationships and transaction boundaries

- `LabEntity.linksTo` holds entity IDs within the inventory or Target
  environment. Deleting an inventory item removes inbound inventory links.
- A migration decision maps a Current snapshot entity to Target entity IDs;
  these mappings are distinct from `linksTo`.
- Current and Target records are nested into the migration-plan JSON payload;
  they are not foreign-key-linked to live inventory.
- `DiscoveryController.apply` is annotated `@Transactional` and performs
  confirmed creates/updates through the entity service. Its transaction must
  roll back the complete batch when a later decision fails.
- Other service methods do not declare explicit transaction boundaries.

## Serialization compatibility

`JacksonConfig` registers custom deserializers:

- `IdentifiersDeserializer` accepts the current object representation and a
  legacy string representation (treated as an IPv4 identifier).
- `PricingLinkDeserializer` accepts the current object representation and a
  legacy string URL.
- Missing newer fields in old payloads rely on model defaults. The Spring
  Jackson configuration writes dates as ISO strings.

Do not change table names, column names/types, enum string values, JSON field
names, legacy string handling, or nested snapshot semantics as part of this
framework migration.
