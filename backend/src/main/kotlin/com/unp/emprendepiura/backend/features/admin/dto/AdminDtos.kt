package com.unp.emprendepiura.backend.features.admin.dto

import com.unp.emprendepiura.backend.features.auth.dto.UsuarioDto
import com.unp.emprendepiura.backend.features.catalog.dto.CategoriaDto
import com.unp.emprendepiura.backend.features.catalog.dto.EmprendimientoDto
import com.unp.emprendepiura.backend.features.catalog.dto.ProductoDto
import com.unp.emprendepiura.backend.features.orders.dto.OrdenDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AdminSnapshotDto(
    val usuarios: List<UsuarioDto>,
    val emprendimientos: List<EmprendimientoDto>,
    val categorias: List<CategoriaDto>,
    val productos: List<ProductoDto>,
    val ordenes: List<OrdenDto>
)

@Serializable
data class ToggleActiveRequest(
    val activo: Boolean
)

@Serializable
data class ResolveStoreRequest(
    val estado: String,
    @SerialName("motivo_revision")
    val motivoRevision: String = ""
)

@Serializable
data class CreateCategoryRequest(
    val nombre: String,
    val icono: String = "category",
    val orden: Int = 0
)

@Serializable
data class ToggleCategoryRequest(
    val activa: Boolean
)

@Serializable
data class ModerateProductRequest(
    val estado: String
)
