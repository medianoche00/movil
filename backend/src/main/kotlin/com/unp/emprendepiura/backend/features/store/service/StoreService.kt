package com.unp.emprendepiura.backend.features.store.service

import com.unp.emprendepiura.backend.core.error.BadRequestException
import com.unp.emprendepiura.backend.core.error.ForbiddenException
import com.unp.emprendepiura.backend.core.error.NotFoundException
import com.unp.emprendepiura.backend.features.catalog.dto.EmprendimientoDto
import com.unp.emprendepiura.backend.features.catalog.dto.ProductoDto
import com.unp.emprendepiura.backend.features.store.dto.ProductUpsertRequest
import com.unp.emprendepiura.backend.features.store.dto.StoreUpsertRequest
import com.unp.emprendepiura.backend.features.store.repository.StoreRepository

class StoreService(private val repository: StoreRepository) {

    suspend fun getMyStore(userId: String): EmprendimientoDto? =
        repository.findByOwnerId(userId)

    suspend fun upsertMyStore(userId: String, req: StoreUpsertRequest): EmprendimientoDto {
        if (req.nombreTienda.isBlank()) throw BadRequestException("El nombre de la tienda es obligatorio.")
        if (req.telefonoContacto.isBlank()) throw BadRequestException("El teléfono de contacto es obligatorio.")
        return repository.upsertStore(userId, req)
    }

    suspend fun cancelPendingApplication(userId: String) {
        val deleted = repository.deletePendingStore(userId)
        if (!deleted) {
            throw BadRequestException("No existe una solicitud pendiente para cancelar.")
        }
    }

    suspend fun getMyProducts(userId: String): List<ProductoDto> {
        val store = requireOwnedStore(userId)
        return repository.listProductsByStore(store.id)
    }

    suspend fun createProduct(userId: String, req: ProductUpsertRequest): ProductoDto {
        val store = requireApprovedStore(userId)
        validateProduct(req)
        return repository.createProduct(store.id, req)
    }

    suspend fun updateProduct(userId: String, productId: String, req: ProductUpsertRequest): ProductoDto {
        val store = requireApprovedStore(userId)
        validateProduct(req)
        return repository.updateProduct(store.id, productId, req)
            ?: throw NotFoundException("Producto no encontrado en tu tienda.")
    }

    suspend fun changeProductStatus(userId: String, productId: String, rawStatus: String) {
        val store = requireApprovedStore(userId)
        val status = rawStatus.trim().uppercase()
        if (status !in setOf("ACTIVO", "PAUSADO")) {
            throw BadRequestException("Estado de producto permitido para emprendedor: ACTIVO o PAUSADO.")
        }
        val updated = repository.updateProductStatus(store.id, productId, status)
        if (!updated) throw NotFoundException("Producto no encontrado en tu tienda.")
    }

    private suspend fun requireOwnedStore(userId: String): EmprendimientoDto =
        repository.findByOwnerId(userId)
            ?: throw NotFoundException("Aún no tienes un emprendimiento registrado.")

    private suspend fun requireApprovedStore(userId: String): EmprendimientoDto {
        val store = requireOwnedStore(userId)
        if (store.estado != "APROBADO") {
            throw ForbiddenException("Tu emprendimiento debe estar APROBADO para gestionar productos.")
        }
        return store
    }

    private fun validateProduct(req: ProductUpsertRequest) {
        if (req.titulo.isBlank()) throw BadRequestException("El título del producto es obligatorio.")
        if (req.precio <= 0.0) throw BadRequestException("El precio debe ser mayor a 0.")
        if (req.stock < 0) throw BadRequestException("El stock no puede ser negativo.")
        if (req.estado !in setOf("ACTIVO", "PAUSADO")) {
            throw BadRequestException("Estado inválido. Usa ACTIVO o PAUSADO.")
        }
    }
}
