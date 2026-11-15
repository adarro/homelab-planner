package dev.homelab.domain

import java.math.BigDecimal
import java.util.UUID

enum class EntityType {
    HARDWARE,
    SOFTWARE,
    SERVICE,
    NETWORK
}

enum class AcquisitionState {
    OWNED,
    TO_PURCHASE
}

data class PricingLink(
    val url: String = "",
    val title: String? = null,
    val price: BigDecimal? = null
)

data class LabEntity(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: EntityType,
    val role: String,
    val acquisitionState: AcquisitionState,
    val description: String = "",
    val ipAddress: String? = null,
    val vlan: Int? = null,
    val requiredNetworkAccess: List<String> = emptyList(),
    val linksTo: List<String> = emptyList(),
    val pricingLinks: List<PricingLink> = emptyList()
)

data class LabEntityInput(
    val name: String,
    val type: EntityType,
    val role: String,
    val acquisitionState: AcquisitionState,
    val description: String = "",
    val ipAddress: String? = null,
    val vlan: Int? = null,
    val requiredNetworkAccess: List<String> = emptyList(),
    val linksTo: List<String> = emptyList(),
    val pricingLinks: List<PricingLink> = emptyList()
)
