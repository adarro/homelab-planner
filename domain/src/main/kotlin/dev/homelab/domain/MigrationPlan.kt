package dev.homelab.domain

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class MigrationDisposition {
    KEEP,
    MOVE,
    REPLACE,
    RETIRE
}

enum class MigrationStatus {
    DRAFT,
    READY
}

data class MigrationDecision(
    val currentEntityId: String,
    val disposition: MigrationDisposition? = null,
    val targetEntityIds: List<String> = emptyList(),
    val retirementNotes: String = "",
    val plannedRetirementDate: LocalDate? = null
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
    val readinessIssues: List<String> = emptyList()
)

data class MigrationPlanInput(
    val name: String,
    val description: String = "",
    val targetEntities: List<LabEntity> = emptyList(),
    val decisions: List<MigrationDecision> = emptyList(),
    val status: MigrationStatus = MigrationStatus.DRAFT
)

data class MigrationPlanCreateInput(
    val name: String,
    val description: String = ""
)
