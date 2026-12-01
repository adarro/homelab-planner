# Migration Planning

## Purpose

Plan a move from the homelab's existing network to a proposed target network
without changing the live inventory or network. A plan should make it clear
which devices and network segments stay, move, get replaced, or are retired.
The primary outcome is a practical retirement plan for equipment that will no
longer be needed in addition to itemizing a list of equipment that will need to be acquired.

## Concepts

- **Current** is a point-in-time snapshot of the existing inventory and
  topology when a migration plan is created. It includes the existing hardware,
  software, services, networks/VLANs, identifiers, access requirements, and
  entity relationships where available.
- **Target** is the proposed future inventory and network topology for that
  plan. It can contain retained or relocated current entities, replacements,
  and new entities. Target edits must not modify the Current snapshot or the
  live inventory.
- **Migration plan** owns both environments and the decisions that connect
  them. Editing an existing inventory entity after plan creation must not
  silently rewrite either environment.

Current and Target are planning data, not separate live workspaces. Creating,
editing, or deleting a plan must not configure devices or make changes to the
actual network.

## Core workflow

1. Create a named migration plan. Capture the existing inventory as its
   **Current** baseline.
2. Review Current devices and networks. Mark each item to **Keep**, **Move**,
   **Replace**, or **Retire**.
3. Build **Target** by carrying forward selected items, changing their proposed
   network placement, adding replacement/new items, and defining target
   networks and VLANs.
4. Review the differences and resolve items that have no decision or target
   disposition.
5. Use the resulting retirement list to track what must be decommissioned.
6. Use the resulting un-aquired list to track what still needs to be acquired.

The initial Target can be seeded from Current so users can make incremental
changes rather than rebuilding the whole topology. Current is read-only after
capture; provide an explicit refresh/re-capture action if baseline updates are
needed, with a warning that it replaces the saved snapshot.

## Functional requirements

### Plan management

- Create, list, rename, and delete migration plans.
- Store a plan name and optional description; allow multiple plans to coexist.
- Show the plan's Current and Target side by side or with a clear environment
  switcher.
- Preserve existing inventory, topology, and network views and behavior.

### Current environment

- Initialize Current from the inventory at plan creation, including network
  entities and links between entities.
- Show each entity's type, role, implementation state, identifiers, VLAN or
  network assignment, and required network access where present.
- Clearly identify Current as the saved baseline and show when it was captured.
- Keep the snapshot independent from subsequent inventory edits.

### Target environment

- Add, edit, and remove proposed hardware, software, services, and networks
  without changing Current or the live inventory.
- Represent target network segments and VLAN IDs and assign target devices and
  services to them. Keep required network-access information visible for
  planning.
- Carry an entity forward from Current when retaining or moving it. Allow a
  proposed replacement or new entity to exist only in Target.
- Keep migration mapping separate from ordinary topology links (`linksTo`):
  links describe relationships in an environment; mappings describe what
  happens to a Current entity in the Target.

### Decisions and retirement

- Record one disposition per Current entity: **Keep**, **Move**, **Replace**,
  or **Retire**.
- Allow a replacement decision to reference one or more proposed Target
  entities. A retained or moved item should identify its corresponding Target
  entity.
- Show retired items in a dedicated retirement list with their type, role,
  current network assignment, decision, and replacement (if any).
- Let users record retirement notes and a planned retirement date. The initial
  version tracks intent only; it does not execute decommissioning.
- Flag incomplete decisions, missing replacements, and references to deleted
  Target entities rather than silently treating them as resolved.

### Comparison and plan status

- Summarize counts for Current entities, Target entities, moved/changed items,
  additions, replacements, and retirements.
- Provide a per-entity comparison of current and target network assignment and
  other changed planning details.
- Show a plan as **Draft** until the user marks it **Ready**. A plan cannot be
  marked Ready while a Current entity has no disposition or a Replace decision
  has no Target replacement.
- Do not imply that Ready means the migration has been performed.

## Initial scope and exclusions

The first release is a manual planning workflow using the existing inventory
as its Current baseline. It should reuse existing entity concepts
(`HARDWARE`, `SOFTWARE`, `SERVICE`, and `NETWORK`) and existing network details
where applicable, while keeping migration-specific data in plan-owned records.

Out of scope for the first release:

- Discovering or polling devices and automatically synchronizing live network
  state.
- Applying configuration to routers, switches, servers, or other equipment.
- Automated dependency analysis, migration scheduling, or downtime estimates.
- Cost calculations or procurement workflows beyond information already
  available on inventory entities.
- Multi-user collaboration, approvals, and audit history.

## Suggested implementation shape

- Add a migration-plan aggregate with a captured Current snapshot, an editable
  Target environment, and per-entity dispositions/replacement mappings.
- Keep plan CRUD and validation in the application layer; expose plan endpoints
  separately from `/api/entities`.
- Persist plan data independently from the existing entity records. The
  current repository stores each entity as JSON, so plan persistence should
  not require rewriting existing inventory payloads.
- Add a Migration Planning navigation view with plan selection/creation,
  Current/Target comparison, disposition editing, and a retirement list.
- Keep snapshot and target validation explicit: target network references must
  resolve within that plan, while Current snapshot references must remain
  stable even if live entities are later edited or deleted.

## Acceptance criteria

1. Creating a plan captures the current devices and network entities, and
   later inventory edits do not change the plan's Current view.
2. A user can create a Target network, add or carry forward entities, and
   assign a target device to a target segment without changing live inventory.
3. A user can mark a current device Retire and see it in the retirement list
   with its current network assignment and retirement notes/date.
4. A user can mark a device Replace and map it to a Target replacement; an
   unmapped replacement prevents the plan from becoming Ready.
5. Every Current entity must have a disposition before the plan becomes Ready.
6. Comparing Current and Target shows network moves, additions, replacements,
   and retirements without conflating migration mappings with topology links.
7. Plans and their environments remain available after an application restart,
   and deleting a plan does not delete or alter inventory entities.
