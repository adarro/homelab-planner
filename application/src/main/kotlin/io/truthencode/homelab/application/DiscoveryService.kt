/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2026
 *
 * Author: Andre White.
 * FILE: DiscoveryService.kt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.truthencode.homelab.application

import io.truthencode.homelab.domain.AcquisitionState
import io.truthencode.homelab.domain.EntityType
import io.truthencode.homelab.domain.IdType
import io.truthencode.homelab.domain.Identifiers
import io.truthencode.homelab.domain.ImplementationState
import io.truthencode.homelab.domain.LabEntity
import io.truthencode.homelab.domain.LabEntityInput
import io.truthencode.homelab.domain.LabEntityRepository
import java.net.InetAddress
import java.time.Instant
import java.util.Locale

class DiscoveryService(
    private val repository: LabEntityRepository,
    private val entityService: LabEntityService,
    private val provider: NetworkDiscoveryProvider,
) {
    fun methods(): List<DiscoveryMethodInfo> =
        listOf(
            DiscoveryMethodInfo(
                "MDNS",
                "mDNS / DNS-SD",
                "Find services advertised on the selected local interface.",
                true,
                "mDNS advertisements are normally limited to the local VLAN.",
            ),
            DiscoveryMethodInfo(
                "DHCP_LEASES",
                "DHCP lease data",
                "Read device addresses from DHCP lease information.",
                false,
                "Requires an explicitly configured router or DHCP source.",
            ),
            DiscoveryMethodInfo(
                "NEIGHBOR_TABLE",
                "ARP / neighbor table",
                "Read recently observed local network neighbors.",
                false,
                "Operating-system neighbor data is not consistently available.",
            ),
            DiscoveryMethodInfo(
                "SSDP_UPNP",
                "SSDP / UPnP",
                "Find services advertising through SSDP or UPnP.",
                false,
                "Not implemented in this release.",
            ),
            DiscoveryMethodInfo(
                "LOCAL_DNS",
                "Local DNS / hostnames",
                "Use local DNS names as discovery clues.",
                false,
                "Requires a configured local DNS source.",
            ),
            DiscoveryMethodInfo(
                "REACHABILITY",
                "Bounded reachability checks",
                "Check user-selected local devices for reachability.",
                false,
                "Not implemented; no address-range scan is performed.",
            ),
        )

    fun interfaces(): List<DiscoveryInterfaceInfo> {
        val networks = repository.findAll().filter { it.type == EntityType.NETWORK }
        return provider.interfaces().map { local ->
            val subnet = "${local.address}/${local.prefixLength}"
            val association = matchNetwork(listOf(local.address), networks)
            DiscoveryInterfaceInfo(
                interfaceName = local.interfaceName,
                displayName = local.displayName,
                address = local.address,
                prefixLength = local.prefixLength,
                subnet = subnet,
                supportsMulticast = local.supportsMulticast,
                networkAssociationStatus = association.status,
                networkEntityId = association.entity?.id,
                networkName = association.entity?.name,
                vlan = association.entity?.vlan,
            )
        }
    }

    fun discover(request: DiscoveryRunRequest): DiscoveryRunResponse {
        require(request.scopeConfirmed) { "Confirm that you are authorized to discover the selected local interface." }
        require(request.methods.isNotEmpty() && request.methods.distinct().size == request.methods.size) {
            "Select at least one discovery method."
        }
        require(request.methods == listOf("MDNS")) {
            "Only mDNS discovery is supported in this release."
        }
        val selected =
            provider.interfaces().firstOrNull {
                it.interfaceName == request.interfaceName && it.address == request.address
            } ?: throw IllegalArgumentException("Select an available local network interface.")
        require(selected.supportsMulticast) { "The selected interface does not support multicast discovery." }

        val startedAt = Instant.now()
        val scan = provider.discoverMdns(selected.interfaceName, selected.address)
        val inventory = repository.findAll()
        val networks = inventory.filter { it.type == EntityType.NETWORK }
        val findings =
            scan.records.map { record ->
                val match = matchInventory(record, inventory)
                val network = matchNetwork(record.addresses, networks)
                val identification = identifySystem(record)
                DiscoveryFinding(
                    name = discoveredName(record),
                    serviceName = record.serviceName,
                    serviceType = record.serviceType,
                    hostName = record.hostName,
                    addresses = record.addresses.distinct(),
                    hardwareAddresses = record.hardwareAddresses.distinct(),
                    port = record.port,
                    properties = record.properties,
                    observedAt = record.observedAt,
                    matchStatus = match.status,
                    matchedEntityId = match.entity?.id,
                    matchEvidence = match.evidence,
                    networkAssociationStatus = network.status,
                    networkEntityId = network.entity?.id,
                    networkName = network.entity?.name,
                    vlan = network.entity?.vlan,
                    identifiedSystem = identification?.first,
                    identificationEvidence = identification?.second,
                )
            }
        val completedAt = Instant.now()
        val visibilityWarnings =
            if (scan.records.isEmpty()) {
                listOf(
                    "No mDNS advertisements were observed. This does not mean no devices exist: mDNS is link-local and may not cross NAT, VLANs, or Wi-Fi client isolation. In WSL 2 NAT mode, Linux sees a virtual interface rather than the Windows LAN interface. To try mirrored networking, add [wsl2] and networkingMode=mirrored to %UserProfile%\\.wslconfig, run wsl --shutdown in PowerShell, then restart the distro (Windows 11 22H2+ and WSL 2.3.17+). Alternatively, run the application on Windows.",
                )
            } else {
                emptyList()
            }
        return DiscoveryRunResponse(
            status = if (scan.warnings.isEmpty()) "COMPLETE" else "PARTIAL",
            interfaceName = selected.interfaceName,
            address = selected.address,
            subnet = "${selected.address}/${selected.prefixLength}",
            startedAt = startedAt,
            completedAt = completedAt,
            findings = findings,
            warnings = scan.warnings + visibilityWarnings,
        )
    }

    fun apply(decisions: List<DiscoveryApplyDecision>): DiscoveryApplyResult {
        var created = 0
        var updated = 0
        var ignored = 0
        var deferred = 0
        val entityIds = mutableListOf<String>()

        decisions.forEach { decision ->
            when (decision.action.uppercase(Locale.ROOT)) {
                "IGNORE" -> ignored++
                "DEFER" -> deferred++
                "CREATE" -> {
                    val name = decision.name?.trim().orEmpty()
                    require(name.isNotBlank()) { "A name is required when adding a discovered entity." }
                    val type = decision.type ?: EntityType.HARDWARE
                    require(type != EntityType.NETWORK) { "Discovered devices cannot be added as network segments." }
                    val entity =
                        entityService.create(
                            LabEntityInput(
                                name = name,
                                type = type,
                                role = "Discovered device or service",
                                acquisitionState = AcquisitionState.OWNED,
                                implementationState = ImplementationState.IN_USE,
                                description = discoveryDescription(decision.finding),
                                vlan =
                                    decision.vlan.also {
                                        require(it == null || it in 1..4094) { "VLAN must be between 1 and 4094." }
                                    },
                                identifiers = identifiers(decision.finding),
                            ),
                        )
                    created++
                    entityIds += entity.id
                }
                "UPDATE" -> {
                    val id =
                        decision.entityId?.takeIf(String::isNotBlank)
                            ?: throw IllegalArgumentException("Choose an existing inventory entity to update.")
                    val current = entityService.get(id)
                    val newName = if (decision.updateName) decision.name?.trim().orEmpty() else current.name
                    require(newName.isNotBlank()) { "An entity name cannot be empty." }
                    val newVlan = if (decision.updateVlan) decision.vlan else current.vlan
                    require(newVlan == null || newVlan in 1..4094) { "VLAN must be between 1 and 4094." }
                    val mergedIdentifiers =
                        (current.identifiers + identifiers(decision.finding))
                            .distinctBy { "${it.id}:${normalizeIdentifier(it.id, it.name.orEmpty())}" }
                    entityService.update(
                        current.id,
                        LabEntityInput(
                            name = newName,
                            type = current.type,
                            role = current.role,
                            acquisitionState = current.acquisitionState,
                            implementationState = current.implementationState,
                            description = current.description,
                            vlan = newVlan,
                            requiredNetworkAccess = current.requiredNetworkAccess,
                            linksTo = current.linksTo,
                            identifiers = mergedIdentifiers,
                            pricingLinks = current.pricingLinks,
                            subnets = current.subnets,
                        ),
                    )
                    updated++
                    entityIds += current.id
                }
                else -> throw IllegalArgumentException("Choose Create, Update, Ignore, or Defer for each finding.")
            }
        }
        return DiscoveryApplyResult(created, updated, ignored, deferred, entityIds)
    }

    private fun identifiers(finding: DiscoveryFinding): List<Identifiers> =
        buildList {
            finding.addresses.forEach { address ->
                val idType = addressType(address)
                require(idType != null) { "Discovery results contain an invalid IP address." }
                add(Identifiers(idType, address))
            }
            finding.hardwareAddresses.forEach { address ->
                require(IdType.BLUETOOTH.validationExpression().matches(address)) {
                    "Discovery results contain an invalid hardware address."
                }
                add(Identifiers(IdType.BLUETOOTH, address))
            }
            finding.hostName?.trim()?.trimEnd('.')?.takeIf(String::isNotBlank)?.let { host ->
                val type = if (IdType.MDNS.validationExpression().matches(host)) IdType.MDNS else IdType.INTERNAL
                add(Identifiers(type, host))
            }
            serialNumber(finding.properties)?.let { add(Identifiers(IdType.SERIAL_NUMBER, it)) }
        }

    private fun addressType(address: String): IdType? {
        if (IdType.IP4_ADDRESS.validationExpression().matches(address)) return IdType.IP4_ADDRESS
        if (!address.contains(':') || !address.matches(Regex("[0-9a-fA-F:.%]+"))) return null
        return runCatching {
            InetAddress.getByName(address.substringBefore('%')).takeIf { it.address.size == 16 }
        }.getOrNull()?.let { IdType.IP6_ADDRESS }
    }

    private fun discoveryDescription(finding: DiscoveryFinding): String =
        "Discovered via mDNS: ${finding.serviceType} (${finding.serviceName})."

    private fun discoveredName(record: MdnsServiceRecord): String =
        record.hostName
            ?.trim()
            ?.trimEnd('.')
            ?.removeSuffix(".local")
            ?.takeIf(String::isNotBlank)
            ?: record.serviceName

    private fun identifySystem(record: MdnsServiceRecord): Pair<String, String>? {
        val observed =
            buildList {
                add("service type" to record.serviceType)
                add("service name" to record.serviceName)
                record.hostName?.let { add("host name" to it) }
                record.properties
                    .filterKeys {
                        it.lowercase(Locale.ROOT) in setOf("device", "manufacturer", "model", "name", "product", "vendor")
                    }.forEach { (key, value) -> add("advertisement property $key" to value) }
            }
        val homeAssistantMatch: (Pair<String, String>) -> Boolean = {
            val value = it.second.lowercase(Locale.ROOT)
            "home-assistant" in value || "homeassistant" in value
        }
        val hubitatMatch: (Pair<String, String>) -> Boolean = {
            "hubitat" in it.second.lowercase(Locale.ROOT)
        }
        return when {
            observed.any(homeAssistantMatch) ->
                observed.first(homeAssistantMatch).let { "Home Assistant" to "${it.first}: ${it.second}" }
            observed.any(hubitatMatch) ->
                observed.first(hubitatMatch).let { "Hubitat Elevation" to "${it.first}: ${it.second}" }
            else -> null
        }
    }

    private fun matchInventory(
        record: MdnsServiceRecord,
        entities: List<LabEntity>,
    ): InventoryMatch {
        val candidateIdentifiers =
            buildList {
                record.addresses.forEach { address -> addressType(address)?.let { add(it to address) } }
                record.hardwareAddresses.forEach { add(IdType.BLUETOOTH to it) }
                record.hostName?.trim()?.trimEnd('.')?.takeIf(String::isNotBlank)?.let { host ->
                    val type = if (IdType.MDNS.validationExpression().matches(host)) IdType.MDNS else IdType.INTERNAL
                    add(type to host)
                }
                serialNumber(record.properties)?.let { add(IdType.SERIAL_NUMBER to it) }
            }
        val matches = linkedMapOf<String, Pair<LabEntity, MutableSet<String>>>()
        entities.forEach { entity ->
            entity.identifiers.forEach { identifier ->
                val value = identifier.name ?: return@forEach
                candidateIdentifiers
                    .filter { (type, observed) ->
                        type == identifier.id && normalizeIdentifier(type, observed) == normalizeIdentifier(type, value)
                    }.forEach { (type, observed) ->
                        val entry = matches.getOrPut(entity.id) { entity to linkedSetOf() }
                        entry.second +=
                            when (type) {
                                IdType.BLUETOOTH -> "MAC address $observed"
                                IdType.IP4_ADDRESS, IdType.IP6_ADDRESS -> "IP address $observed"
                                IdType.SERIAL_NUMBER -> "Serial number $observed"
                                else -> "Hostname $observed"
                            }
                    }
            }
        }
        if (matches.size != 1) return InventoryMatch(if (matches.isEmpty()) "NONE" else "AMBIGUOUS")
        val (entity, evidence) = matches.values.single()
        return InventoryMatch("SUGGESTED", entity, evidence.toList())
    }

    private fun normalizeIdentifier(
        type: IdType,
        value: String,
    ): String =
        when (type) {
            IdType.BLUETOOTH -> value.filter(Char::isLetterOrDigit).lowercase(Locale.ROOT)
            IdType.IP4_ADDRESS -> value.split('.').joinToString(".") { it.toIntOrNull()?.toString() ?: it }
            IdType.IP6_ADDRESS ->
                runCatching {
                    InetAddress.getByName(value.substringBefore('%')).address.joinToString("") {
                        (it.toInt() and 0xff).toString(16).padStart(2, '0')
                    }
                }.getOrDefault(value.substringBefore('%').lowercase(Locale.ROOT))
            IdType.SERIAL_NUMBER -> value.trim()
            else -> value.trim().trimEnd('.').lowercase(Locale.ROOT)
        }

    private fun serialNumber(properties: Map<String, String>): String? =
        properties.entries.firstNotNullOfOrNull { (key, value) ->
            val propertyName = key.filter(Char::isLetterOrDigit).lowercase(Locale.ROOT)
            value
                .trim()
                .takeIf {
                    propertyName == "serial" || propertyName == "serialno" || propertyName == "serialnumber"
                }?.takeIf(String::isNotEmpty)
        }

    private fun matchNetwork(
        addresses: List<String>,
        networks: List<LabEntity>,
    ): NetworkMatch {
        val matches =
            networks.filter { entity ->
                entity.subnets.any { subnet ->
                    val parsed = NetworkSubnet.parse(subnet)
                    addresses.any(parsed::contains)
                }
            }
        return when (matches.size) {
            0 -> NetworkMatch("NONE")
            1 -> NetworkMatch("UNIQUE", matches.single())
            else -> NetworkMatch("AMBIGUOUS")
        }
    }

    private data class InventoryMatch(
        val status: String,
        val entity: LabEntity? = null,
        val evidence: List<String> = emptyList(),
    )

    private data class NetworkMatch(
        val status: String,
        val entity: LabEntity? = null,
    )
}
