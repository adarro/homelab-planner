package dev.homelab.domain

interface LabEntityRepository {
    fun findAll(): List<LabEntity>
    fun findById(id: String): LabEntity?
    fun save(entity: LabEntity): LabEntity
    fun deleteById(id: String)
}
