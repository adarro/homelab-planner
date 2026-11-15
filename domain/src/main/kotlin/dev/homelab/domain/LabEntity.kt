package dev.homelab.domain

import java.math.BigDecimal
import java.util.UUID

enum class ImplementationState {
    /**
     * This entity is not yet implemented.
     * This should be the default state of not yet acquired and purchased but not yet set up Entities.
     */
    NOT_IMPLEMENTED,

    /**
     * entity is currently in production
     */
    IN_USE,

    /**
     * entity is no longer used
     */
    RETIRED
}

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
    val implementationState: ImplementationState = ImplementationState.NOT_IMPLEMENTED,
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
    val implementationState: ImplementationState = ImplementationState.NOT_IMPLEMENTED,
    val description: String = "",
    val ipAddress: String? = null,
    val vlan: Int? = null,
    val requiredNetworkAccess: List<String> = emptyList(),
    val linksTo: List<String> = emptyList(),
    val pricingLinks: List<PricingLink> = emptyList()
)
