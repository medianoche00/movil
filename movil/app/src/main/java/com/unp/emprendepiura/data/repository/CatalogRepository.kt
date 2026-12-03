package com.unp.emprendepiura.data.repository

import com.unp.emprendepiura.core.network.ApiClient
import com.unp.emprendepiura.core.network.ApiClient.bodyOrThrow
import com.unp.emprendepiura.data.dto.CategoriaDto
import com.unp.emprendepiura.data.dto.EmprendimientoDto
import com.unp.emprendepiura.data.dto.ProductoDto
import com.unp.emprendepiura.data.dto.toDomain
import com.unp.emprendepiura.domain.model.Categoria
import com.unp.emprendepiura.domain.model.Emprendimiento
import com.unp.emprendepiura.domain.model.Producto
import io.ktor.client.request.get
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Archivo: CatalogRepository.kt
 * Proposito: Consultas publicas de catalogo, categorias, productos activos y emprendimientos
 *            aprobados contra el backend Kotlin/Ktor en AWS EC2 + refresco periodico.
 */
class CatalogRepository {

    @Serializable
    private data class ProductoApiDto(
        val id: String = "",
        @SerialName("emprendimiento_id")
        val emprendimientoId: String,
        @SerialName("categoria_id")
        val categoriaId: String,
        val titulo: String,
        val descripcion: String = "",
        val precio: Double,
        val stock: Int = 1,
        @SerialName("zona_piura")
        val zonaPiura: String = "Campus UNP",
        @SerialName("imagen_url")
        val imagenUrl: String? = null,
        val estado: String = "ACTIVO",
        val destacado: Boolean = false,
        @SerialName("nombre_tienda")
        val nombreTienda: String = "",
        @SerialName("nombre_categoria")
        val nombreCategoria: String = ""
    )

    suspend fun getCategoriasActivas(): List<Categoria> {
        return ApiClient.http.get("api/v1/catalog/categorias")
            .bodyOrThrow<List<CategoriaDto>>()
            .map { it.toDomain() }
    }

    suspend fun getEmprendimientosAprobados(): List<Emprendimiento> {
        return ApiClient.http.get("api/v1/catalog/emprendimientos")
            .bodyOrThrow<List<EmprendimientoDto>>()
            .map { it.toDomain() }
    }

    suspend fun getProductosActivos(): List<Producto> {
        return ApiClient.http.get("api/v1/catalog/productos")
            .bodyOrThrow<List<ProductoApiDto>>()
            .map { dto ->
                ProductoDto(
                    id = dto.id,
                    emprendimientoId = dto.emprendimientoId,
                    categoriaId = dto.categoriaId,
                    titulo = dto.titulo,
                    descripcion = dto.descripcion,
                    precio = dto.precio,
                    stock = dto.stock,
                    zonaPiura = dto.zonaPiura,
                    imagenUrl = dto.imagenUrl,
                    estado = dto.estado,
                    destacado = dto.destacado
                ).toDomain(
                    nombreTienda = dto.nombreTienda.ifBlank { "Emprendimiento Local" },
                    nombreCategoria = dto.nombreCategoria.ifBlank { "General" }
                )
            }
    }

    suspend fun getEmprendimientoPorId(id: String): Emprendimiento? {
        return runCatching {
            ApiClient.http.get("api/v1/catalog/emprendimientos/$id")
                .bodyOrThrow<EmprendimientoDto>()
                .toDomain()
        }.getOrNull()
    }

    /**
     * Refresco periodico ligero del catalogo contra AWS EC2 para mantener stock sincronizado.
     */
    fun observarCatalogoRealtime(): Flow<Unit> = flow {
        while (true) {
            delay(25_000)
            emit(Unit)
        }
    }
}
