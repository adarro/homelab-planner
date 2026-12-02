/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2026
 *
 * Author: Andre White.
 * FILE: DiscoveryServiceTest.kt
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
import io.truthencode.homelab.domain.LabEntityRepository
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiscoveryServiceTest {
    private val repository = InMemoryLabEntityRepository()
    private val entityService = LabEntityService(repository)
    private val provider = FakeNetworkDiscoveryProvider()
    private val service = DiscoveryService(repository, entityService, provider)
    private val networkInterface =
        LocalNetworkInterfaceAddress(
            interfaceName = "eth0",
            displayName = "Ethernet",
            address = "192.168.20.5",
            prefixLength = 24,
            supportsMulticast = true,
        )
    private val record =
        MdnsServiceRecord(
            serviceName = "homeassistant",
            serviceType = "_home-assistant._tcp.local.",
            hostName = "homeassistant.local.",
            addresses = listOf("192.168.20.20"),
            hardwareAddresses = emptyList(),
            port = 8123,
            properties = mapOf("path" to "/"),
            observedAt = Instant.parse("2026-01-01T00:00:00Z"),
        )

    @Test
    fun `catalog distinguishes supported mDNS from unavailable candidates`() {
        val methods = service.methods()

        assertTrue(methods.single { it.id == "MDNS" }.supported)
        assertFalse(methods.single { it.id == "DHCP_LEASES" }.supported)
        assertTrue(methods.any { it.id == "NEIGHBOR_TABLE" })
    }

    @Test
    fun `discovery suggests a unique IP match without changing inventory`() {
        val existing =
            repository.save(
                entity(
                    id = "ha",
                    name = "Home Assistant",
                    identifiers = listOf(Identifiers(IdType.IP4_ADDRESS, "192.168.20.20")),
                ),
            )
        provider.records = listOf(record)

        val result = service.discover(DiscoveryRunRequest("eth0", "192.168.20.5", listOf("MDNS"), true))

        assertEquals("COMPLETE", result.status)
        assertEquals(existing.id, result.findings.single().matchedEntityId)
        assertEquals("SUGGESTED", result.findings.single().matchStatus)
        assertEquals(existing, repository.findById(existing.id))
    }

    @Test
    fun `empty mDNS results warn that devices may be hidden by network boundaries`() {
        val result = service.discover(DiscoveryRunRequest("eth0", "192.168.20.5", listOf("MDNS"), true))

        assertEquals("COMPLETE", result.status)
        assertTrue(result.findings.isEmpty())
        assertTrue(result.warnings.single().contains("does not mean no devices exist"))
        assertTrue(result.warnings.single().contains("WSL 2 NAT mode"))
    }

    @Test
    fun `discovery marks conflicting identifier matches ambiguous`() {
        repository.save(
            entity(
                "first",
                "First",
                identifiers = listOf(Identifiers(IdType.IP4_ADDRESS, "192.168.20.20")),
            ),
        )
        repository.save(
            entity(
                "second",
                "Second",
                identifiers = listOf(Identifiers(IdType.MDNS, "homeassistant.local")),
            ),
        )
        provider.records = listOf(record)

        val result = service.discover(DiscoveryRunRequest("eth0", "192.168.20.5", listOf("MDNS"), true))

        assertEquals("AMBIGUOUS", result.findings.single().matchStatus)
        assertNull(result.findings.single().matchedEntityId)
    }

    @Test
    fun `discovery uses a matching MAC when an observed method provides one`() {
        val existing =
            repository.save(
                entity(
                    id = "ha",
                    name = "Home Assistant",
                    identifiers = listOf(Identifiers(IdType.BLUETOOTH, "aa:bb:cc:dd:ee:ff")),
                ),
            )
        provider.records = listOf(record.copy(hardwareAddresses = listOf("aa:bb:cc:dd:ee:ff")))

        val result = service.discover(DiscoveryRunRequest("eth0", "192.168.20.5", listOf("MDNS"), true))

        assertEquals(existing.id, result.findings.single().matchedEntityId)
        assertTrue(
            result.findings
                .single()
                .matchEvidence
                .single()
                .startsWith("MAC address"),
        )
    }

    @Test
    fun `discovery matches an advertised serial number`() {
        val existing =
            repository.save(
                entity(
                    id = "ha",
                    name = "Home Assistant",
                    identifiers = listOf(Identifiers(IdType.SERIAL_NUMBER, "SN-123")),
                ),
            )
        provider.records = listOf(record.copy(properties = mapOf("serial_number" to "SN-123")))

        val result = service.discover(DiscoveryRunRequest("eth0", "192.168.20.5", listOf("MDNS"), true))

        assertEquals(existing.id, result.findings.single().matchedEntityId)
        assertTrue(
            result.findings
                .single()
                .matchEvidence
                .contains("Serial number SN-123"),
        )
    }

    @Test
    fun `system identification is backed by an observed advertisement`() {
        provider.records =
            listOf(
                record.copy(
                    serviceName = "Hubitat Elevation",
                    serviceType = "_http._tcp.local.",
                    hostName = "hubitat.local.",
                ),
            )

        val result = service.discover(DiscoveryRunRequest("eth0", "192.168.20.5", listOf("MDNS"), true))

        assertEquals("Hubitat Elevation", result.findings.single().identifiedSystem)
        assertTrue(
            result.findings
                .single()
                .identificationEvidence!!
                .contains("Hubitat"),
        )
    }

    @Test
    fun `interface and finding are associated with a configured subnet but do not infer a VLAN`() {
        repository.save(
            entity(
                id = "iot",
                name = "IoT",
                type = EntityType.NETWORK,
                vlan = null,
                subnets = listOf("192.168.20.0/24"),
            ),
        )
        provider.records = listOf(record)

        val interfaces = service.interfaces()
        val result = service.discover(DiscoveryRunRequest("eth0", "192.168.20.5", listOf("MDNS"), true))

        assertEquals("UNIQUE", interfaces.single().networkAssociationStatus)
        assertNull(interfaces.single().vlan)
        assertEquals("iot", result.findings.single().networkEntityId)
        assertNull(result.findings.single().vlan)
    }

    @Test
    fun `confirmed update merges observed identifiers and preserves existing details`() {
        provider.records = listOf(record)
        val existing =
            repository.save(
                entity(
                    id = "ha",
                    name = "Home Assistant",
                    description = "My carefully maintained description",
                    vlan = 20,
                    identifiers = listOf(Identifiers(IdType.INTERNAL, "ha.internal")),
                ),
            )

        val result =
            service.apply(
                listOf(
                    DiscoveryApplyDecision(
                        action = "UPDATE",
                        finding = service.discover(DiscoveryRunRequest("eth0", "192.168.20.5", listOf("MDNS"), true)).findings.single(),
                        entityId = existing.id,
                    ),
                ),
            )

        val updated = repository.findById(existing.id)!!
        assertEquals(1, result.updated)
        assertEquals(existing.name, updated.name)
        assertEquals(existing.description, updated.description)
        assertEquals(existing.vlan, updated.vlan)
        assertTrue(updated.identifiers.contains(Identifiers(IdType.INTERNAL, "ha.internal")))
        assertTrue(updated.identifiers.contains(Identifiers(IdType.IP4_ADDRESS, "192.168.20.20")))
        assertTrue(updated.identifiers.contains(Identifiers(IdType.MDNS, "homeassistant.local")))
    }

    @Test
    fun `deferred findings do not alter inventory`() {
        provider.records = listOf(record)
        val initial = repository.save(entity("ha", "Home Assistant"))
        val finding = service.discover(DiscoveryRunRequest("eth0", "192.168.20.5", listOf("MDNS"), true)).findings.single()

        val result = service.apply(listOf(DiscoveryApplyDecision(action = "DEFER", finding = finding)))

        assertEquals(0, result.created + result.updated)
        assertEquals(initial, repository.findById(initial.id))
    }

    @Test
    fun `confirmed create stores only user-approved candidate details`() {
        provider.records = listOf(record)
        val finding = service.discover(DiscoveryRunRequest("eth0", "192.168.20.5", listOf("MDNS"), true)).findings.single()

        val result =
            service.apply(
                listOf(
                    DiscoveryApplyDecision(
                        action = "CREATE",
                        finding = finding,
                        name = "Living room controller",
                        type = EntityType.SERVICE,
                    ),
                ),
            )

        val created = repository.findById(result.entityIds.single())!!
        assertEquals(1, result.created)
        assertEquals("Living room controller", created.name)
        assertEquals(EntityType.SERVICE, created.type)
        assertTrue(created.identifiers.contains(Identifiers(IdType.IP4_ADDRESS, "192.168.20.20")))
        assertTrue(created.identifiers.contains(Identifiers(IdType.MDNS, "homeassistant.local")))
    }

    @Test
    fun `confirmed create stores a serial number advertised by mDNS`() {
        provider.records = listOf(record.copy(properties = mapOf("serialNumber" to "  SN-123  ")))
        val finding = service.discover(DiscoveryRunRequest("eth0", "192.168.20.5", listOf("MDNS"), true)).findings.single()

        val result =
            service.apply(
                listOf(
                    DiscoveryApplyDecision(action = "CREATE", finding = finding, name = "Living room controller"),
                ),
            )

        val created = repository.findById(result.entityIds.single())!!
        assertTrue(created.identifiers.contains(Identifiers(IdType.SERIAL_NUMBER, "SN-123")))
    }

    private fun entity(
        id: String,
        name: String,
        type: EntityType = EntityType.HARDWARE,
        vlan: Int? = null,
        description: String = "",
        identifiers: List<Identifiers> = emptyList(),
        subnets: List<String> = emptyList(),
    ) = LabEntity(
        id = id,
        name = name,
        type = type,
        role = "Device",
        acquisitionState = AcquisitionState.OWNED,
        implementationState = ImplementationState.IN_USE,
        description = description,
        vlan = vlan,
        identifiers = identifiers,
        subnets = subnets,
    )

    private inner class FakeNetworkDiscoveryProvider : NetworkDiscoveryProvider {
        var records = emptyList<MdnsServiceRecord>()

        override fun interfaces() = listOf(networkInterface)

        override fun discoverMdns(
            interfaceName: String,
            address: String,
        ) = MdnsDiscoveryResult(records = records)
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
