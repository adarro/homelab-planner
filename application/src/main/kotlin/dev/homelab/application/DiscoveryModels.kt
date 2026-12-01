package dev.homelab.application

import dev.homelab.domain.EntityType
import java.time.Instant
import java.util.UUID

data class LocalNetworkInterfaceAddress(
    val interfaceName: String,
    val displayName: String,
    val address: String,
    val prefixLength: Int,
    val supportsMulticast: Boolean
)

data class MdnsServiceRecord(
    val serviceName: String,
    val serviceType: String,
    val hostName: String?,
    val addresses: List<String>,
    val hardwareAddresses: List<String> = emptyList(),
    val port: Int? = null,
    val properties: Map<String, String> = emptyMap(),
    val observedAt: Instant = Instant.now()
)

data class MdnsDiscoveryResult(
    val records: List<MdnsServiceRecord> = emptyList(),
    val warnings: List<String> = emptyList()
)

interface NetworkDiscoveryProvider {
    fun interfaces(): List<LocalNetworkInterfaceAddress>
    fun discoverMdns(interfaceName: String, address: String): MdnsDiscoveryResult
}

data class DiscoveryMethodInfo(
    val id: String,
    val name: String,
    val description: String,
    val supported: Boolean,
    val limitation: String
)

data class DiscoveryInterfaceInfo(
    val interfaceName: String,
    val displayName: String,
    val address: String,
    val prefixLength: Int,
    val subnet: String,
    val supportsMulticast: Boolean,
    val networkAssociationStatus: String,
    val networkEntityId: String? = null,
    val networkName: String? = null,
    val vlan: Int? = null
)

data class DiscoveryRunRequest(
    val interfaceName: String,
    val address: String,
    val methods: List<String>,
    val scopeConfirmed: Boolean = false
)

data class DiscoveryFinding(
    val id: String = UUID.randomUUID().toString(),
    val method: String = "MDNS",
    val name: String,
    val serviceName: String,
    val serviceType: String,
    val hostName: String?,
    val addresses: List<String>,
    val hardwareAddresses: List<String>,
    val port: Int?,
    val properties: Map<String, String>,
    val observedAt: Instant,
    val matchStatus: String,
    val matchedEntityId: String? = null,
    val matchEvidence: List<String> = emptyList(),
    val networkAssociationStatus: String,
    val networkEntityId: String? = null,
    val networkName: String? = null,
    val vlan: Int? = null,
    val identifiedSystem: String? = null,
    val identificationEvidence: String? = null
)

data class DiscoveryRunResponse(
    val status: String,
    val interfaceName: String,
    val address: String,
    val subnet: String,
    val startedAt: Instant,
    val completedAt: Instant,
    val findings: List<DiscoveryFinding>,
    val warnings: List<String> = emptyList()
)

data class DiscoveryApplyDecision(
    val action: String,
    val finding: DiscoveryFinding,
    val entityId: String? = null,
    val name: String? = null,
    val type: EntityType? = null,
    val vlan: Int? = null,
    val updateName: Boolean = false,
    val updateVlan: Boolean = false
)

data class DiscoveryApplyResult(
    val created: Int,
    val updated: Int,
    val ignored: Int,
    val deferred: Int,
    val entityIds: List<String>
)
