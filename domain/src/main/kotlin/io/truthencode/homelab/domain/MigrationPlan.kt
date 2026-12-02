/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2026
 *
 * Author: Andre White.
 * FILE: MigrationPlan.kt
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

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class MigrationDisposition {
    KEEP,
    MOVE,
    REPLACE,
    RETIRE,
}

enum class MigrationStatus {
    DRAFT,
    READY,
}

data class MigrationDecision(
    val currentEntityId: String,
    val disposition: MigrationDisposition? = null,
    val targetEntityIds: List<String> = emptyList(),
    val retirementNotes: String = "",
    val plannedRetirementDate: LocalDate? = null,
)

data class MigrationPlan(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val capturedAt: Instant = Instant.now(),
    val currentEntities: List<LabEntity> = emptyList(),
    val targetEntities: List<LabEntity> = emptyList(),
    val decisions: List<MigrationDecision> = emptyList(),
    val status: MigrationStatus = MigrationStatus.DRAFT,
    val readinessIssues: List<String> = emptyList(),
)

data class MigrationPlanInput(
    val name: String,
    val description: String = "",
    val targetEntities: List<LabEntity> = emptyList(),
    val decisions: List<MigrationDecision> = emptyList(),
    val status: MigrationStatus = MigrationStatus.DRAFT,
)

data class MigrationPlanCreateInput(
    val name: String,
    val description: String = "",
)
