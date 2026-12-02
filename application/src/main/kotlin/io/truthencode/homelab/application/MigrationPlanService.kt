/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2026
 *
 * Author: Andre White.
 * FILE: MigrationPlanService.kt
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

import io.truthencode.homelab.domain.EntityType
import io.truthencode.homelab.domain.LabEntityRepository
import io.truthencode.homelab.domain.MigrationDecision
import io.truthencode.homelab.domain.MigrationDisposition
import io.truthencode.homelab.domain.MigrationPlan
import io.truthencode.homelab.domain.MigrationPlanInput
import io.truthencode.homelab.domain.MigrationPlanRepository
import io.truthencode.homelab.domain.MigrationStatus
import java.time.Instant

class MigrationPlanService(
    private val planRepository: MigrationPlanRepository,
    private val entityRepository: LabEntityRepository,
) {
    fun list(): List<MigrationPlan> = planRepository.findAll().map(::withReadinessIssues)

    fun get(id: String): MigrationPlan = withReadinessIssues(requirePlan(id))

    fun create(
        name: String,
        description: String = "",
    ): MigrationPlan {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty()) { "Plan name is required." }
        val current = entityRepository.findAll()
        val plan =
            MigrationPlan(
                name = normalizedName,
                description = description.trim(),
                currentEntities = current,
                decisions = current.map { MigrationDecision(currentEntityId = it.id) },
            )
        return saveWithReadiness(plan)
    }

    fun update(
        id: String,
        input: MigrationPlanInput,
    ): MigrationPlan {
        val existing = requirePlan(id)
        val name = input.name.trim()
        require(name.isNotEmpty()) { "Plan name is required." }
        require(input.description.length <= 1000) { "Plan description cannot exceed 1000 characters." }

        val targetEntities =
            input.targetEntities.map { entity ->
                entity.copy(
                    name = entity.name.trim(),
                    role = entity.role.trim(),
                    description = entity.description.trim(),
                    subnets =
                        entity.subnets
                            .map(String::trim)
                            .filter(String::isNotEmpty)
                            .distinct(),
                    requiredNetworkAccess =
                        entity.requiredNetworkAccess
                            .map(String::trim)
                            .filter(String::isNotEmpty)
                            .distinct(),
                    linksTo = entity.linksTo.distinct(),
                    identifiers =
                        entity.identifiers
                            .map { it.copy(name = it.name?.trim()?.takeIf(String::isNotEmpty)) }
                            .filter { !it.name.isNullOrBlank() }
                            .distinct(),
                )
            }
        require(targetEntities.all { it.name.isNotEmpty() && it.role.isNotEmpty() }) {
            "Target entity name and role are required."
        }
        require(targetEntities.map { it.id }.distinct().size == targetEntities.size) {
            "Target entity IDs must be unique."
        }
        require(targetEntities.all { it.id.isNotBlank() }) {
            "Target entity IDs are required."
        }
        require(targetEntities.all { it.vlan == null || it.vlan in 1..4094 }) {
            "VLAN must be between 1 and 4094."
        }
        targetEntities.flatMap { it.subnets }.forEach { NetworkSubnet.parse(it) }
        require(targetEntities.all { entity -> entity.identifiers.all { it.port == null || it.port in 1..65535 } }) {
            "Port must be between 1 and 65535."
        }

        val currentIds = existing.currentEntities.mapTo(mutableSetOf()) { it.id }
        require(input.decisions.all { it.currentEntityId in currentIds }) {
            "Decisions must reference entities in the Current snapshot."
        }
        val decisionsByCurrentId = input.decisions.associateBy { it.currentEntityId }
        require(decisionsByCurrentId.size == input.decisions.size) {
            "Each Current entity can have only one decision."
        }
        val decisions =
            existing.currentEntities.map { current ->
                val decision = decisionsByCurrentId[current.id] ?: MigrationDecision(current.id)
                decision.copy(
                    targetEntityIds =
                        decision.targetEntityIds
                            .map(String::trim)
                            .filter(String::isNotEmpty)
                            .distinct(),
                    retirementNotes = decision.retirementNotes.trim(),
                )
            }

        val updated =
            existing.copy(
                name = name,
                description = input.description.trim(),
                targetEntities = targetEntities,
                decisions = decisions,
                status = input.status,
                readinessIssues = emptyList(),
            )
        val issues = readinessIssues(updated)
        require(updated.status != MigrationStatus.READY || issues.isEmpty()) {
            "Plan cannot be marked Ready: ${issues.joinToString(" ")}"
        }
        return saveWithReadiness(updated)
    }

    fun refreshCurrent(id: String): MigrationPlan {
        val existing = requirePlan(id)
        val current = entityRepository.findAll()
        val existingDecisions = existing.decisions.associateBy { it.currentEntityId }
        val refreshed =
            existing.copy(
                capturedAt = Instant.now(),
                currentEntities = current,
                decisions = current.map { existingDecisions[it.id] ?: MigrationDecision(it.id) },
                status = MigrationStatus.DRAFT,
                readinessIssues = emptyList(),
            )
        return saveWithReadiness(refreshed)
    }

    fun delete(id: String) {
        requirePlan(id)
        planRepository.deleteById(id)
    }

    private fun requirePlan(id: String): MigrationPlan =
        planRepository.findById(id) ?: throw MigrationPlanNotFoundException("No migration plan exists with id '$id'.")

    private fun saveWithReadiness(plan: MigrationPlan): MigrationPlan {
        val enriched = withReadinessIssues(plan)
        return planRepository.save(enriched)
    }

    private fun withReadinessIssues(plan: MigrationPlan): MigrationPlan = plan.copy(readinessIssues = readinessIssues(plan))

    private fun readinessIssues(plan: MigrationPlan): List<String> {
        val issues = mutableListOf<String>()
        val currentIds = plan.currentEntities.mapTo(mutableSetOf()) { it.id }
        val targetById = plan.targetEntities.associateBy { it.id }
        val decisions = plan.decisions.associateBy { it.currentEntityId }

        plan.currentEntities.forEach { entity ->
            val decision = decisions[entity.id]
            when (decision?.disposition) {
                null -> issues += "${entity.name} needs a disposition."
                MigrationDisposition.KEEP, MigrationDisposition.MOVE -> {
                    if (decision.targetEntityIds.size != 1) {
                        issues += "${entity.name} must map to exactly one Target entity."
                    }
                }
                MigrationDisposition.REPLACE -> {
                    if (decision.targetEntityIds.isEmpty()) {
                        issues += "${entity.name} needs at least one Target replacement."
                    }
                }
                MigrationDisposition.RETIRE -> {
                    if (decision.targetEntityIds.isNotEmpty()) {
                        issues += "${entity.name} is marked Retire and cannot map to Target entities."
                    }
                }
            }
            decision?.targetEntityIds.orEmpty().forEach { targetId ->
                if (targetId !in targetById) {
                    issues += "${entity.name} references a missing Target entity."
                }
            }
        }

        val duplicateVlans =
            plan.targetEntities
                .filter { it.type == EntityType.NETWORK && it.vlan != null }
                .groupingBy { it.vlan }
                .eachCount()
                .filterValues { it > 1 }
                .keys
        duplicateVlans.forEach { issues += "Target VLAN $it is assigned to more than one network." }

        plan.targetEntities.forEach { entity ->
            entity.linksTo.forEach { linkedId ->
                if (linkedId == entity.id) issues += "${entity.name} cannot link to itself."
                if (linkedId !in targetById) issues += "${entity.name} links to a missing Target entity."
            }
            if (entity.type != EntityType.NETWORK &&
                entity.vlan != null &&
                plan.targetEntities.none { it.type == EntityType.NETWORK && it.vlan == entity.vlan }
            ) {
                issues += "${entity.name} uses VLAN ${entity.vlan}, which has no Target network."
            }
        }
        if (plan.decisions.any { it.currentEntityId !in currentIds }) {
            issues += "A decision references an entity outside the Current snapshot."
        }
        return issues.distinct()
    }
}

class MigrationPlanNotFoundException(
    message: String,
) : RuntimeException(message)
