/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2026
 *
 * Author: Andre White.
 * FILE: LabEntityService.kt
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

import io.truthencode.homelab.domain.IdType
import io.truthencode.homelab.domain.LabEntity
import io.truthencode.homelab.domain.LabEntityInput
import io.truthencode.homelab.domain.LabEntityRepository
import java.math.BigDecimal

class LabEntityService(
    private val repository: LabEntityRepository,
) {
    fun list(): List<LabEntity> = repository.findAll()

    fun get(id: String): LabEntity = repository.findById(id) ?: throw EntityNotFoundException("No homelab entity exists with id '$id'.")

    fun create(input: LabEntityInput): LabEntity {
        validateSerialNumbers(input)
        val normalized = normalize(input)
        validate(normalized)
        return repository.save(
            LabEntity(
                name = normalized.name,
                type = normalized.type,
                role = normalized.role,
                acquisitionState = normalized.acquisitionState,
                implementationState = normalized.implementationState,
                description = normalized.description,
                vlan = normalized.vlan,
                requiredNetworkAccess = normalized.requiredNetworkAccess,
                linksTo = normalized.linksTo,
                identifiers = normalized.identifiers,
                pricingLinks = normalized.pricingLinks,
                subnets = normalized.subnets,
            ),
        )
    }

    fun update(
        id: String,
        input: LabEntityInput,
    ): LabEntity {
        get(id)
        validateSerialNumbers(input)
        val normalized = normalize(input)
        validate(normalized, currentId = id)
        return repository.save(
            LabEntity(
                id = id,
                name = normalized.name,
                type = normalized.type,
                role = normalized.role,
                acquisitionState = normalized.acquisitionState,
                implementationState = normalized.implementationState,
                description = normalized.description,
                vlan = normalized.vlan,
                requiredNetworkAccess = normalized.requiredNetworkAccess,
                linksTo = normalized.linksTo,
                identifiers = normalized.identifiers,
                pricingLinks = normalized.pricingLinks,
                subnets = normalized.subnets,
            ),
        )
    }

    fun delete(id: String) {
        get(id)
        repository
            .findAll()
            .filter { id in it.linksTo }
            .forEach { repository.save(it.copy(linksTo = it.linksTo.filterNot { target -> target == id })) }
        repository.deleteById(id)
    }

    private fun validateSerialNumbers(input: LabEntityInput) {
        input.identifiers
            .filter { it.id == IdType.SERIAL_NUMBER }
            .forEach {
                require(!it.name.isNullOrBlank()) {
                    "Serial number is required when using the serial number identifier."
                }
            }
    }

    private fun normalize(input: LabEntityInput): LabEntityInput =
        input.copy(
            name = input.name.trim(),
            role = input.role.trim(),
            description = input.description.trim(),
            subnets =
                input.subnets
                    .map(String::trim)
                    .filter(String::isNotEmpty)
                    .distinct(),
            requiredNetworkAccess =
                input.requiredNetworkAccess
                    .map(String::trim)
                    .filter(String::isNotEmpty)
                    .distinct(),
            linksTo = input.linksTo.distinct(),
            identifiers =
                input.identifiers
                    .map { ident ->
                        ident.copy(
                            name = ident.name?.trim()?.takeIf(String::isNotEmpty),
                            port = ident.port,
                        )
                    }.filter { !it.name.isNullOrBlank() }
                    .distinct(),
            pricingLinks =
                input.pricingLinks
                    .map { link ->
                        link.copy(
                            url = link.url.trim(),
                            title = link.title?.trim()?.takeIf(String::isNotEmpty),
                            price = link.price,
                        )
                    }.filter { it.url.isNotEmpty() }
                    .distinct(),
        )

    private fun validate(
        input: LabEntityInput,
        currentId: String? = null,
    ) {
        require(input.name.isNotBlank()) { "Name is required." }
        require(input.role.isNotBlank()) { "Role is required." }
        require(input.vlan == null || input.vlan in 1..4094) { "VLAN must be between 1 and 4094." }
        require(input.type != io.truthencode.homelab.domain.EntityType.NETWORK || input.subnets.isNotEmpty()) {
            "Network segments must include at least one subnet."
        }
        input.subnets.forEach(NetworkSubnet::parse)
        require(input.identifiers.all { it.port == null || it.port in 1..65535 }) { "Port must be between 1 and 65535." }
        require(
            input.pricingLinks.all { link ->
                val price = link.price
                price == null || price >= BigDecimal.ZERO
            },
        ) { "Price cannot be negative." }
        require(input.linksTo.none { it == currentId }) { "An entity cannot be linked to itself." }
        val existingIds = repository.findAll().mapTo(mutableSetOf()) { it.id }
        require(input.linksTo.all(existingIds::contains)) { "Links must reference existing entities." }
    }
}

class EntityNotFoundException(
    message: String,
) : RuntimeException(message)
