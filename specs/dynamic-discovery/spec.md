# Feature Specification: Dynamic Discovery

**Governed by**: No project constitution was found.  
**Feature Branch**: `feat/currentToFuture`  
**Created**: 2026-11-30  
**Status**: Draft  
**Input**: “We want the ability to modify our inventory by checking the current network. Ideally we will want to match existing entry details such as an IP or MAC where possible. We want to enumerate possible discovery methods including mDNS as several smart home entities including HomeAssistant and Hubitat Elevation publish and discovery via that method. We will also need a way to set or determine which VLAN(s) we are currently on. VLANs will likely need a netmask or subnet field.”

## Scope Baseline

- **Discovery method**: Reviewed the feature request and the existing project overview and inventory entity model in [README.md](../../README.md) and [LabEntity.kt](../../domain/src/main/kotlin/io/truthencode/homelab/domain/LabEntity.kt).
- **Total items discovered**: 6 feature areas in the request: network discovery, matching, discovery-method selection, mDNS/smart-home discovery, VLAN identification, and VLAN subnet data.
- **Items in scope**: All 6 areas. The feature discovers and presents candidates, supports matching against inventory, and only changes inventory after user review. It does not configure network equipment or claim to identify VLAN IDs that are not observable.

## User Scenarios & Testing

### User Story 1 — Discover devices and review inventory changes (Priority: P1)

As a homelab operator, I want to check a selected local network and review the devices found so that I can bring my inventory up to date without losing information I entered previously.

**Why this priority**: Reviewing network findings against existing inventory is the core outcome of Dynamic Discovery.

**Independent Test**: Run discovery against a test network with known findings and an existing inventory entry; verify the result is matched or presented as a new candidate, then verify inventory changes only after the user confirms them.

**Acceptance Scenarios**:

1. **Given** a configured, in-scope local network and an available discovery method, **When** the user starts discovery, **Then** the user sees findings, the method that found each one, and when it was observed.
2. **Given** a finding uniquely matches an inventory entry, **When** results are shown, **Then** the existing entry is suggested as a match and its current values are visible before any update.
3. **Given** findings are ready for review, **When** the user accepts selected changes, **Then** only the selected inventory entries are created or updated.
4. **Given** the user cancels or dismisses a discovery run, **When** the run ends, **Then** no inventory entry is changed.

### User Story 2 — Discover mDNS-advertising smart-home systems (Priority: P1)

As a homelab operator, I want mDNS advertisements to be included in discovery so that systems such as Home Assistant or Hubitat Elevation can be found when they advertise discoverable services on my network.

**Why this priority**: The request specifically identifies mDNS as an important discovery method for smart-home systems.

**Independent Test**: Provide known mDNS service advertisements, including examples associated with Home Assistant and Hubitat, and verify that the findings show their advertised host/service information without inventing unadvertised device details.

**Acceptance Scenarios**:

1. **Given** an mDNS-capable selected network and a device advertising a discoverable service, **When** the user runs mDNS discovery, **Then** the service and available host/address details appear as a finding.
2. **Given** a service advertisement associated with Home Assistant or Hubitat, **When** it is received, **Then** the system presents the advertised information and any identification as a candidate, not as a guarantee that every device or child entity has been discovered.
3. **Given** mDNS is unavailable across a selected network boundary or returns no findings, **When** the run completes, **Then** the user is told that mDNS visibility is limited and is not shown a false “no devices exist” conclusion. When running under WSL 2 NAT, the user is told that the virtual Linux interface does not provide the Windows LAN interface and is directed to mirrored networking or running the application on Windows.

### User Story 3 — Identify and manage network segments (Priority: P2)

As a homelab operator, I want to record VLANs and their subnets, and see what network the application can observe, so that discovery findings can be associated with the right segment without guessing a VLAN ID.

**Why this priority**: Segment context supports accurate discovery and avoids attributing devices to the wrong VLAN.

**Independent Test**: Configure multiple VLANs with distinct subnets; provide local interface and device addresses; verify findings map to the appropriate subnet and the VLAN ID remains unknown where it cannot be observed.

**Acceptance Scenarios**:

1. **Given** a configured VLAN and subnet, **When** a finding’s address belongs to that subnet, **Then** the finding is associated with that VLAN as a subnet-based match.
2. **Given** the current interface address and subnet are observable but the VLAN tag/ID is not, **When** the user views network context, **Then** the subnet is shown and the VLAN ID is marked unknown rather than inferred.
3. **Given** overlapping or conflicting configured subnets, **When** a finding could belong to more than one segment, **Then** the system requests user selection or leaves the VLAN association unresolved.

### Edge Cases

- The same IP address may be reassigned to a different device; an IP-only match must not silently overwrite an existing entry.
- A device may report different addresses or names through different discovery methods; conflicting findings must be shown as ambiguous.
- A device may advertise mDNS services but not expose a stable MAC address, or mDNS may be blocked between VLANs.
- A scan may return partial results, time out, or encounter an unavailable interface or discovery source; any available findings remain distinguishable from a complete result.
- An interface may have multiple addresses, belong to a subnet with no configured VLAN, or expose no VLAN ID.
- A configured subnet may overlap another subnet or include addresses outside the currently attached local network; the user must resolve scope or association rather than receive a silent guess.
- Discovery may find a router, gateway, virtual service, or repeat advertisement rather than a unique physical device; findings must not imply a one-to-one relationship without evidence.

## Requirements

### Functional Requirements

- **REQ-001**: The system MUST let the user start a discovery run for a selected, explicitly in-scope local network or network interface and show the scope before the run begins.
- **REQ-002**: The system MUST provide a discovery-method catalog that identifies each method’s purpose, prerequisites, availability, and known limitations. Candidate methods to evaluate include mDNS/DNS-SD, DHCP lease data, ARP or neighbor information, SSDP/UPnP advertisements, local DNS/hostnames, and bounded reachability checks. Methods not implemented or available MUST be clearly labeled as such.
- **REQ-003**: The system MUST support mDNS discovery and present the service type, advertised name/hostname, available addresses, and observation time when those values are present.
- **REQ-004**: The system MUST present Home Assistant and Hubitat Elevation identification only when supported by observed advertisement information, and MUST NOT claim to discover every device or child entity managed by those systems.
- **REQ-005**: Each finding MUST identify the discovery method(s) that produced it, its observed network address and hardware address when available, advertised names/services when available, and the time it was observed.
- **REQ-006**: The system MUST compare findings with inventory entries using available identifiers, including MAC and IP addresses, and MUST show the evidence for a suggested match. A match MUST be marked ambiguous when evidence is conflicting or insufficient.
- **REQ-007**: The system MUST allow the user to accept, edit, ignore, or defer each new or changed finding before applying it to inventory.
- **REQ-008**: The system MUST NOT create or modify inventory entries merely because discovery ran. It MUST apply only changes explicitly confirmed by the user.
- **REQ-009**: When updating a matched entry, the system MUST preserve existing fields and user-maintained values unless the user explicitly selects a replacement value. The review must identify which values came from discovery.
- **REQ-010**: The system MUST let the user create and edit VLAN records with a VLAN ID when known and at least one subnet expressed as a network prefix or an address and netmask. VLAN IDs MUST be limited to 1–4094; a subnet may be recorded when its VLAN ID is unknown.
- **REQ-011**: The system MUST show locally observable network context, including active interface, local address, and subnet when available. It MUST distinguish observed values from user-configured VLAN associations and MUST NOT infer a VLAN ID solely from an IP address or subnet.
- **REQ-012**: The system MUST associate findings with a configured VLAN when their addresses match exactly one configured subnet, and MUST leave the association unresolved or ask the user when there is no match or more than one match.
- **REQ-013**: The system MUST report partial completion and method-specific failures, and MUST retain available findings for review when another method fails.
- **REQ-014**: Discovery MUST be limited to the user-selected, explicitly authorized local scope; it MUST NOT expand to public address ranges or change network-device configuration.
- **REQ-015**: The system MUST show when a run completed and distinguish “no findings” from an unavailable, unsupported, or incomplete discovery method.
- **REQ-016**: Discovery findings and inventory data MUST remain local to the application unless a future, explicitly configured integration is added.

### Key Entities

- **Discovery Run**: A user-initiated check of a selected local interface or network scope, including the selected methods, start/completion state, and findings.
- **Discovery Method**: A named way to obtain candidate device or service information, with availability, prerequisites, source, and limitations.
- **Discovery Finding**: An observed address, name, service, or other identifying detail with its source method, observation time, and any suggested inventory match.
- **VLAN / Network Segment**: A user-managed network segment with a VLAN ID when known and one or more subnet/netmask definitions.
- **Inventory Match**: A suggested relationship between a finding and an existing inventory entry, including match evidence and ambiguity.
- **Inventory Entity**: An existing homelab record that can be reviewed and selectively updated using confirmed discovery data.

## Success Criteria

### Measurable Outcomes

- **SC-001**: In a controlled test network, every expected supported-method finding is presented with its source method and observation time.
- **SC-002**: In a test set with unique MAC matches, all findings are suggested against the corresponding inventory entries; IP-only conflicts are surfaced for review instead of silently merged.
- **SC-003**: In all acceptance tests, cancelling a run or ignoring a finding leaves the corresponding inventory data unchanged.
- **SC-004**: Users can complete review of a discovery run by accepting, editing, ignoring, or deferring every finding without being forced to apply the entire run.
- **SC-005**: In tests with a known subnet and unknown VLAN tag, the subnet is displayed and no VLAN ID is fabricated; ambiguous subnet matches remain unresolved.
- **SC-006**: For supported mDNS test advertisements, the system presents the advertised service/host details, and does not report unadvertised devices or child entities as discovered.

## Assumptions

- The application remains local-first, consistent with the existing project overview; network findings and inventory records are not sent to an external service by default.
- The operator is responsible for selecting networks they are authorized to inspect. Discovery is intentionally review-driven and does not perform configuration changes.
- A host can often observe its local interface address and subnet, but cannot reliably observe the VLAN ID on every network. A VLAN ID is recorded as unknown unless explicitly configured or provided by a trustworthy source.
- The first implementation must include mDNS as a supported method. The method catalog may describe other candidates as unavailable or future options; listing a candidate does not imply it is implemented.
- Matching is advisory. MAC addresses are stronger matching evidence than IP addresses, and an IP address alone is not sufficient to silently replace an inventory record.
- “Home Assistant” and “Hubitat Elevation” refer to systems that may advertise recognizable services; discovery depends on the services actually advertised and reachable from the selected network.
- A VLAN may have more than one subnet, and an observed subnet may exist without a known VLAN ID.
