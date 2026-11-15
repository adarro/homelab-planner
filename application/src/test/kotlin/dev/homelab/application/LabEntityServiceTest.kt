package dev.homelab.application

import dev.homelab.domain.AcquisitionState
import dev.homelab.domain.EntityType
import dev.homelab.domain.LabEntity
import dev.homelab.domain.LabEntityInput
import dev.homelab.domain.LabEntityRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LabEntityServiceTest {
    private val repository = InMemoryLabEntityRepository()
    private val service = LabEntityService(repository)
    private val input = LabEntityInput(
        name = "  NAS  ",
        type = EntityType.HARDWARE,
        role = " Storage ",
        acquisitionState = AcquisitionState.TO_PURCHASE,
        vlan = 30,
        requiredNetworkAccess = listOf(" LAN ", "LAN")
    )

    @Test
    fun `create normalizes user input`() {
        val entity = service.create(input)

        assertEquals("NAS", entity.name)
        assertEquals("Storage", entity.role)
        assertEquals(listOf("LAN"), entity.requiredNetworkAccess)
        assertEquals(30, entity.vlan)
    }

    @Test
    fun `create normalizes pricing links`() {
        val entityWithLinks = service.create(input.copy(
            pricingLinks = listOf(" https://example.com/nas ", "https://shop.example.com/item", "  ")
        ))

        assertEquals(listOf("https://example.com/nas", "https://shop.example.com/item"), entityWithLinks.pricingLinks)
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
