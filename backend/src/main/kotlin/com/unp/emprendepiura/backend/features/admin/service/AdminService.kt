package com.unp.emprendepiura.backend.features.admin.service

import com.unp.emprendepiura.backend.core.error.BadRequestException
import com.unp.emprendepiura.backend.core.error.NotFoundException
import com.unp.emprendepiura.backend.features.admin.dto.AdminSnapshotDto
import com.unp.emprendepiura.backend.features.admin.dto.CreateCategoryRequest
import com.unp.emprendepiura.backend.features.admin.dto.ResolveStoreRequest
import com.unp.emprendepiura.backend.features.admin.repository.AdminRepository
import com.unp.emprendepiura.backend.features.catalog.dto.CategoriaDto

class AdminService(private val repository: AdminRepository) {

    suspend fun getSnapshot(): AdminSnapshotDto = repository.getFullSnapshot()

    suspend fun setUserActive(userId: String, active: Boolean) {
        if (!repository.setUserActive(userId, active)) {
            throw NotFoundException("Usuario no encontrado.")
        }
    }

    suspend fun resolveStore(storeId: String, req: ResolveStoreRequest) {
        val status = req.estado.trim().uppercase()
        if (status !in setOf("PENDIENTE", "APROBADO", "SUSPENDIDO")) {
            throw BadRequestException("Estado inválido. Usa PENDIENTE, APROBADO o SUSPENDIDO.")
        }
        if (!repository.resolveStore(storeId, status, req.motivoRevision)) {
            throw NotFoundException("Emprendimiento no encontrado.")
        }
    }

    suspend fun createCategory(req: CreateCategoryRequest): CategoriaDto {
        if (req.nombre.isBlank()) throw BadRequestException("El nombre de la categoría es obligatorio.")
        return repository.createCategory(req)
    }

    suspend fun setCategoryActive(categoryId: String, active: Boolean) {
        if (!repository.setCategoryActive(categoryId, active)) {
            throw NotFoundException("Categoría no encontrada.")
        }
    }

    suspend fun moderateProduct(productId: String, rawStatus: String) {
        val status = rawStatus.trim().uppercase()
        if (status !in setOf("ACTIVO", "PAUSADO", "OCULTO_ADMIN")) {
            throw BadRequestException("Estado de producto inválido.")
        }
        if (!repository.moderateProduct(productId, status)) {
            throw NotFoundException("Producto no encontrado.")
        }
    }
}
