/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2026
 *
 * Author: Andre White.
 * FILE: LabEntityServiceTest.kt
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
import io.truthencode.homelab.domain.PricingLink
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LabEntityServiceTest {
    private val repository = InMemoryLabEntityRepository()
    private val service = LabEntityService(repository)
    private val input =
        LabEntityInput(
            name = "  NAS  ",
            type = EntityType.HARDWARE,
            role = " Storage ",
            acquisitionState = AcquisitionState.TO_PURCHASE,
            implementationState = ImplementationState.NOT_IMPLEMENTED,
            vlan = 30,
            requiredNetworkAccess = listOf(" LAN ", "LAN"),
        )

    @Test
    fun `create normalizes user input`() {
        val entity = service.create(input)

        assertEquals("NAS", entity.name)
        assertEquals("Storage", entity.role)
        assertEquals(AcquisitionState.TO_PURCHASE, entity.acquisitionState)
        assertEquals(ImplementationState.NOT_IMPLEMENTED, entity.implementationState)
        assertEquals(listOf("LAN"), entity.requiredNetworkAccess)
        assertEquals(30, entity.vlan)
    }

    @Test
    fun `update preserves implementation state`() {
        val entity = service.create(input)
        val updated = service.update(entity.id, input.copy(implementationState = ImplementationState.IN_USE))

        assertEquals(ImplementationState.IN_USE, updated.implementationState)
    }

    @Test
    fun `create normalizes pricing links`() {
        val entityWithLinks =
            service.create(
                input.copy(
                    pricingLinks =
                        listOf(
                            PricingLink(" https://example.com/nas ", " Amazon ", BigDecimal("399.99")),
                            PricingLink("https://shop.example.com/item", "  ", null),
                            PricingLink("  ", "Invalid Link", BigDecimal("10.00")),
                        ),
                ),
            )

        assertEquals(
            listOf(
                PricingLink("https://example.com/nas", "Amazon", BigDecimal("399.99")),
                PricingLink("https://shop.example.com/item", null, null),
            ),
            entityWithLinks.pricingLinks,
        )
    }

    @Test
    fun `create normalizes identifiers`() {
        val entityWithIdentifiers =
            service.create(
                input.copy(
                    identifiers =
                        listOf(
                            Identifiers(IdType.IP4_ADDRESS, " 192.168.1.100 ", 8080),
                            Identifiers(IdType.INTERNAL, "  host.local  "),
                            Identifiers(IdType.SERIAL_NUMBER, " SN /#123 "),
                            Identifiers(IdType.EXTERNAL, "   ", 443),
                            Identifiers(IdType.MDNS, null, 80),
                        ),
                ),
            )

        assertEquals(
            listOf(
                Identifiers(IdType.IP4_ADDRESS, "192.168.1.100", 8080),
                Identifiers(IdType.INTERNAL, "host.local", null),
                Identifiers(IdType.SERIAL_NUMBER, "SN /#123", null),
            ),
            entityWithIdentifiers.identifiers,
        )
    }

    @Test
    fun `create rejects invalid port in identifiers`() {
        assertFailsWith<IllegalArgumentException> {
            service.create(
                input.copy(
                    identifiers = listOf(Identifiers(IdType.IP4_ADDRESS, "192.168.1.100", 0)),
                ),
            )
        }

        assertFailsWith<IllegalArgumentException> {
            service.create(
                input.copy(
                    identifiers = listOf(Identifiers(IdType.IP4_ADDRESS, "192.168.1.100", 70000)),
                ),
            )
        }
    }

    @Test
    fun `create rejects a missing or blank serial number`() {
        listOf(null, "", "   ").forEach { serialNumber ->
            assertFailsWith<IllegalArgumentException> {
                service.create(
                    input.copy(
                        identifiers = listOf(Identifiers(IdType.SERIAL_NUMBER, serialNumber)),
                    ),
                )
            }
        }
    }

    @Test
    fun `create rejects negative price in pricing links`() {
        assertFailsWith<IllegalArgumentException> {
            service.create(
                input.copy(
                    pricingLinks = listOf(PricingLink("https://example.com", "Store", BigDecimal("-10.00"))),
                ),
            )
        }
    }

    @Test
    fun `network segments require a valid subnet`() {
        assertFailsWith<IllegalArgumentException> {
            service.create(input.copy(type = EntityType.NETWORK))
        }
        assertFailsWith<IllegalArgumentException> {
            service.create(input.copy(type = EntityType.NETWORK, subnets = listOf("192.168.20.0/255.0.255.0")))
        }

        val network =
            service.create(
                input.copy(
                    type = EntityType.NETWORK,
                    vlan = null,
                    subnets = listOf("192.168.20.0/24"),
                ),
            )

        assertEquals(listOf("192.168.20.0/24"), network.subnets)
        assertEquals(null, network.vlan)
    }

    @Test
    fun `update rejects a missing relationship`() {
        assertFailsWith<IllegalArgumentException> {
            service.create(input.copy(linksTo = listOf("not-in-the-lab")))
        }
    }

    @Test
    fun `deleting an entity removes inbound relationships`() {
        val target = service.create(input.copy(name = "Switch", linksTo = emptyList()))
        val dependent = service.create(input.copy(name = "Server", linksTo = listOf(target.id)))

        service.delete(target.id)

        assertTrue(repository.findById(target.id) == null)
        assertTrue(repository.findById(dependent.id)!!.linksTo.isEmpty())
    }

    private class InMemoryLabEntityRepository : LabEntityRepository {
        private val entities = linkedMapOf<String, LabEntity>()

        override fun findAll(): List<LabEntity> = entities.values.toList()

        override fun findById(id: String): LabEntity? = entities[id]

        override fun save(entity: LabEntity): LabEntity {
            entities[entity.id] = entity
            return entity
        }

        override fun deleteById(id: String) {
            entities.remove(id)
        }
    }
}
