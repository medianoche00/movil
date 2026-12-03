package com.unp.emprendepiura.backend.features.catalog.service

import com.unp.emprendepiura.backend.core.error.NotFoundException
import com.unp.emprendepiura.backend.features.catalog.dto.CategoriaDto
import com.unp.emprendepiura.backend.features.catalog.dto.EmprendimientoDto
import com.unp.emprendepiura.backend.features.catalog.dto.ProductoDto
import com.unp.emprendepiura.backend.features.catalog.repository.CatalogRepository

class CatalogService(private val repository: CatalogRepository) {

    suspend fun getActiveCategories(): List<CategoriaDto> =
        repository.getActiveCategories()

    suspend fun getApprovedStores(): List<EmprendimientoDto> =
        repository.getApprovedStores()

    suspend fun getStoreById(storeId: String): EmprendimientoDto =
        repository.getStoreById(storeId)
            ?: throw NotFoundException("Emprendimiento no encontrado.")

    suspend fun getActiveProducts(
        categoryId: String? = null,
        zone: String? = null,
        query: String? = null
    ): List<ProductoDto> = repository.getActiveProducts(categoryId, zone, query)

    suspend fun getProductById(productId: String): ProductoDto =
        repository.getProductById(productId)
            ?: throw NotFoundException("Producto no encontrado.")
}
