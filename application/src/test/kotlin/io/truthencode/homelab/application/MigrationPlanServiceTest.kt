/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2026
 *
 * Author: Andre White.
 * FILE: MigrationPlanServiceTest.kt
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
import io.truthencode.homelab.domain.ImplementationState
import io.truthencode.homelab.domain.LabEntity
import io.truthencode.homelab.domain.LabEntityRepository
import io.truthencode.homelab.domain.MigrationDecision
import io.truthencode.homelab.domain.MigrationDisposition
import io.truthencode.homelab.domain.MigrationPlan
import io.truthencode.homelab.domain.MigrationPlanInput
import io.truthencode.homelab.domain.MigrationPlanRepository
import io.truthencode.homelab.domain.MigrationStatus
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MigrationPlanServiceTest {
    private val currentEntity =
        LabEntity(
            id = "switch",
            name = "Core switch",
            type = EntityType.HARDWARE,
            role = "Network switch",
            acquisitionState = AcquisitionState.OWNED,
            implementationState = ImplementationState.IN_USE,
        )
    private val entityRepository = InMemoryEntityRepository(listOf(currentEntity))
    private val planRepository = InMemoryPlanRepository()
    private val service = MigrationPlanService(planRepository, entityRepository)

    @Test
    fun `create captures a Current snapshot independent of live inventory`() {
        val plan = service.create("  Network refresh  ", "  Replace core devices  ")
        entityRepository.save(currentEntity.copy(name = "Renamed in inventory"))

        val loaded = service.get(plan.id)

        assertEquals("Network refresh", loaded.name)
        assertEquals("Replace core devices", loaded.description)
        assertEquals("Core switch", loaded.currentEntities.single().name)
        assertEquals(null, loaded.decisions.single().disposition)
        assertEquals(MigrationStatus.DRAFT, loaded.status)
    }

    @Test
    fun `Ready plan accepts retirement details once all Current entities have a decision`() {
        val plan = service.create("Retirement")
        val decision =
            MigrationDecision(
                currentEntityId = currentEntity.id,
                disposition = MigrationDisposition.RETIRE,
                retirementNotes = "Recycle after cutover",
                plannedRetirementDate = LocalDate.parse("2027-03-01"),
            )

        val updated =
            service.update(
                plan.id,
                MigrationPlanInput(
                    name = plan.name,
                    decisions = listOf(decision),
                    status = MigrationStatus.READY,
                ),
            )

        assertEquals(MigrationStatus.READY, updated.status)
        assertEquals(emptyList(), updated.readinessIssues)
        assertEquals("Recycle after cutover", updated.decisions.single().retirementNotes)
        assertEquals(LocalDate.parse("2027-03-01"), updated.decisions.single().plannedRetirementDate)
    }

    @Test
    fun `Ready plan rejects a missing Target mapping`() {
        val plan = service.create("Missing replacement")

        val error =
            assertFailsWith<IllegalArgumentException> {
                service.update(
                    plan.id,
                    MigrationPlanInput(
                        name = plan.name,
                        decisions =
                            listOf(
                                MigrationDecision(
                                    currentEntityId = currentEntity.id,
                                    disposition = MigrationDisposition.REPLACE,
                                    targetEntityIds = listOf("deleted-target"),
                                ),
                            ),
                        status = MigrationStatus.READY,
                    ),
                )
            }

        assertTrue(error.message!!.contains("missing Target entity"))
    }

    @Test
    fun `Ready plan requires each assigned Target VLAN to exist in Target`() {
        val current = currentEntity.copy(vlan = 10)
        val service =
            MigrationPlanService(
                InMemoryPlanRepository(),
                InMemoryEntityRepository(listOf(current)),
            )
        val plan = service.create("Target VLAN")

        val error =
            assertFailsWith<IllegalArgumentException> {
                service.update(
                    plan.id,
                    MigrationPlanInput(
                        name = plan.name,
                        targetEntities = listOf(current.copy(id = "target-switch", name = "Target switch")),
                        decisions =
                            listOf(
                                MigrationDecision(
                                    currentEntityId = current.id,
                                    disposition = MigrationDisposition.MOVE,
                                    targetEntityIds = listOf("target-switch"),
                                ),
                            ),
                        status = MigrationStatus.READY,
                    ),
                )
            }

        assertTrue(error.message!!.contains("has no Target network"))
    }

    private class InMemoryEntityRepository(
        initial: List<LabEntity>,
    ) : LabEntityRepository {
        private val entities = initial.associateByTo(linkedMapOf()) { it.id }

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

    private class InMemoryPlanRepository : MigrationPlanRepository {
        private val plans = linkedMapOf<String, MigrationPlan>()

        override fun findAll(): List<MigrationPlan> = plans.values.toList()

        override fun findById(id: String): MigrationPlan? = plans[id]

        override fun save(plan: MigrationPlan): MigrationPlan {
            plans[plan.id] = plan
            return plan
        }

        override fun deleteById(id: String) {
            plans.remove(id)
        }
    }
}
