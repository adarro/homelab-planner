/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2015-2026
 *
 * Author: Andre White.
 * FILE: LabEntity.kt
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
package io.truthencode.homelab.domain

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
    RETIRED,
}

enum class EntityType {
    HARDWARE,
    SOFTWARE,
    SERVICE,
    NETWORK,
}

enum class AcquisitionState {
    OWNED,
    TO_PURCHASE,
}

/**
 * Qualifies an Identifier
 */
enum class IdClass {
    /**
     * Identifies a NIC, Bluetooth or Wireless Device connection
     */
    MAC_ADDRESS,

    /**
     * IP4 or IP6 Internet Address
     */
    IP_ADDRESS,

    /**
     * DNS friendly name such as www.microsoft.com
     */
    HOST_NAME,

    /**
     * Vendor or product-specific identifier for an entity
     */
    SERIAL_NUMBER,
}

enum class IdType(
    val idClass: IdClass,
) {
    /**
     * BLE and other Bluetooth devices
     */
    BLUETOOTH(IdClass.MAC_ADDRESS) {
        override fun validationExpression(): Regex = "^[0-9a-fA-F]{2}([-:]?)[0-9a-fA-F]{2}(\\1[0-9a-fA-F]{2}){4}$".toRegex()
    },

    /**
     * Raw IP 4 Addresses
     */
    IP4_ADDRESS(IdClass.IP_ADDRESS) {
        override fun validationExpression(): Regex =
            "^(?:(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$".toRegex()
    },

    /**
     * IP version 6 addresses
     */
    IP6_ADDRESS(IdClass.IP_ADDRESS) {
        override fun validationExpression(): Regex = "^(?:[0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4}$".toRegex()
    },

    /**
     * mDNS broadcast address
     * Generally does not work across VLAN's
     */
    MDNS(IdClass.HOST_NAME) {
        /**
         * Valid mDNS (Multicast DNS) names strictly use the `.local`.
         * A valid mDNS name consists of a hostname label followed by the .local suffix (e.g., Eadu.local, raspberrypi.local)
         */
        override fun validationExpression(): Regex = "^[a-zA-Z0-9-_]+\\.local$".toRegex(RegexOption.IGNORE_CASE)
    },

    /**
     * External URL such as subdomain.mydomain.com
     */
    EXTERNAL(IdClass.HOST_NAME) {
        override fun validationExpression(): Regex = "^([a-zA-Z0-9]([a-zA-Z0-9\\-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,}$".toRegex()
    },

    /**
     * local name such as a computer or network name
     */
    INTERNAL(IdClass.HOST_NAME) {
        /**
         * This should accept a valid NETBIOS, Linux or macOS name
         */
        override fun validationExpression(): Regex = "^[a-zA-Z0-9_.-]+$".toRegex()
    },

    /**
     * Vendor or product-specific serial number
     */
    SERIAL_NUMBER(IdClass.SERIAL_NUMBER) {
        override fun validationExpression(): Regex = "(?s).+".toRegex()
    }, ;

    abstract fun validationExpression(): Regex
}

data class PricingLink(
    val url: String = "",
    val title: String? = null,
    val price: BigDecimal? = null,
)

data class Identifiers
    @JvmOverloads
    constructor(
        val id: IdType = IdType.IP4_ADDRESS,
        val name: String? = null,
        val port: Int? = null,
    )

data class LabEntity
    @JvmOverloads
    constructor(
        val id: String = UUID.randomUUID().toString(),
        val name: String,
        val type: EntityType,
        val role: String,
        val acquisitionState: AcquisitionState,
        val implementationState: ImplementationState = ImplementationState.NOT_IMPLEMENTED,
        val description: String = "",
        val vlan: Int? = null,
        val requiredNetworkAccess: List<String> = emptyList(),
        val linksTo: List<String> = emptyList(),
        val identifiers: List<Identifiers> = emptyList(),
        val pricingLinks: List<PricingLink> = emptyList(),
        val subnets: List<String> = emptyList(),
    )

data class LabEntityInput
    @JvmOverloads
    constructor(
        val name: String,
        val type: EntityType,
        val role: String,
        val acquisitionState: AcquisitionState,
        val implementationState: ImplementationState = ImplementationState.NOT_IMPLEMENTED,
        val description: String = "",
        val vlan: Int? = null,
        val requiredNetworkAccess: List<String> = emptyList(),
        val linksTo: List<String> = emptyList(),
        val identifiers: List<Identifiers> = emptyList(),
        val pricingLinks: List<PricingLink> = emptyList(),
        val subnets: List<String> = emptyList(),
    )
