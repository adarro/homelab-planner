package dev.homelab.domain

interface MigrationPlanRepository {
    fun findAll(): List<MigrationPlan>
    fun findById(id: String): MigrationPlan?
    fun save(plan: MigrationPlan): MigrationPlan
    fun deleteById(id: String)
}
