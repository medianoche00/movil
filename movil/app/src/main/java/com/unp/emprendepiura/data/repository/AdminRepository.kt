package com.unp.emprendepiura.data.repository

import com.unp.emprendepiura.core.network.ApiClient
import com.unp.emprendepiura.core.network.ApiClient.bodyOrThrow
import com.unp.emprendepiura.core.network.ApiClient.ensureSuccess
import com.unp.emprendepiura.data.dto.CategoriaDto
import com.unp.emprendepiura.data.dto.EmprendimientoDto
import com.unp.emprendepiura.data.dto.OrdenDto
import com.unp.emprendepiura.data.dto.ProductoDto
import com.unp.emprendepiura.data.dto.UsuarioRowDto
import com.unp.emprendepiura.data.dto.toDomain
import com.unp.emprendepiura.domain.model.AdminDashboardStats
import com.unp.emprendepiura.domain.model.Categoria
import com.unp.emprendepiura.domain.model.Emprendimiento
import com.unp.emprendepiura.domain.model.EstadoEmprendimiento
import com.unp.emprendepiura.domain.model.EstadoProducto
import com.unp.emprendepiura.domain.model.Orden
import com.unp.emprendepiura.domain.model.Producto
import com.unp.emprendepiura.domain.model.Usuario
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Archivo: AdminRepository.kt
 * Proposito: Operaciones administrativas contra el backend Kotlin/Ktor en AWS EC2.
 */
class AdminRepository {

    data class AdminSnapshot(
        val stats: AdminDashboardStats,
        val usuarios: List<Usuario>,
        val emprendimientos: List<Emprendimiento>,
        val categorias: List<Categoria>,
        val productos: List<Producto>,
        val ordenes: List<Orden>
    )

    @Serializable
    private data class AdminSnapshotApiDto(
        val usuarios: List<UsuarioRowDto> = emptyList(),
        val emprendimientos: List<EmprendimientoDto> = emptyList(),
        val categorias: List<CategoriaDto> = emptyList(),
        val productos: List<ProductoDto> = emptyList(),
        val ordenes: List<OrdenDto> = emptyList()
    )

    @Serializable
    private data class ToggleActiveReqDto(val activo: Boolean)

    @Serializable
    private data class ResolveStoreReqDto(
        val estado: String,
        @SerialName("motivo_revision")
        val motivoRevision: String = ""
    )

    @Serializable
    private data class CreateCategoryReqDto(
        val nombre: String,
        val icono: String = "category",
        val orden: Int = 0
    )

    @Serializable
    private data class ToggleCategoryReqDto(val activa: Boolean)

    @Serializable
    private data class ModerateProductReqDto(val estado: String)

    suspend fun getSnapshotCompleto(): AdminSnapshot {
        val raw = ApiClient.http.get("api/v1/admin/snapshot")
            .bodyOrThrow<AdminSnapshotApiDto>()

        val usuarios = raw.usuarios.map { it.toDomain() }
        val tiendas = raw.emprendimientos.map { it.toDomain() }
            .sortedBy {
                when (it.estado) {
                    EstadoEmprendimiento.PENDIENTE -> 0
                    EstadoEmprendimiento.APROBADO -> 1
                    EstadoEmprendimiento.SUSPENDIDO -> 2
                }
            }
        val tiendasMap = tiendas.associateBy { it.id }
        val usuariosMap = usuarios.associateBy { it.id }
        val categorias = raw.categorias.map { it.toDomain() }
        val categoriasMap = categorias.associateBy { it.id }

        val productos = raw.productos.map { dto ->
            dto.toDomain(
                nombreTienda = tiendasMap[dto.emprendimientoId]?.nombreTienda ?: "Emprendimiento",
                nombreCategoria = categoriasMap[dto.categoriaId]?.nombre ?: "General"
            )
        }

        val ordenes = raw.ordenes.map { dto ->
            dto.toDomain(
                nombreTienda = tiendasMap[dto.emprendimientoId]?.nombreTienda ?: "Emprendimiento",
                nombreComprador = usuariosMap[dto.compradorId]?.nombre ?: "Comprador"
            )
        }

        val stats = AdminDashboardStats(
            totalUsuarios = usuarios.size,
            emprendimientosAprobados = tiendas.count { it.estado == EstadoEmprendimiento.APROBADO },
            emprendimientosPendientes = tiendas.count { it.estado == EstadoEmprendimiento.PENDIENTE },
            productosActivos = productos.count { it.estado == EstadoProducto.ACTIVO },
            totalOrdenes = ordenes.size,
            montoTotalVentas = raw.ordenes
                .filter { it.estado != "CANCELADO" }
                .sumOf { it.total }
        )

        return AdminSnapshot(
            stats = stats,
            usuarios = usuarios,
            emprendimientos = tiendas,
            categorias = categorias,
            productos = productos,
            ordenes = ordenes
        )
    }

    suspend fun cambiarEstadoActivoUsuario(usuarioId: String, activo: Boolean) {
        ApiClient.http.patch("api/v1/admin/usuarios/$usuarioId/activo") {
            contentType(ContentType.Application.Json)
            setBody(ToggleActiveReqDto(activo = activo))
        }.ensureSuccess()
    }

    suspend fun resolverEmprendimiento(
        emprendimientoId: String,
        nuevoEstado: EstadoEmprendimiento,
        motivo: String = ""
    ) {
        ApiClient.http.patch("api/v1/admin/emprendimientos/$emprendimientoId/estado") {
            contentType(ContentType.Application.Json)
            setBody(ResolveStoreReqDto(estado = nuevoEstado.name, motivoRevision = motivo.trim()))
        }.ensureSuccess()
    }

    suspend fun crearCategoria(nombre: String, orden: Int): Categoria {
        return ApiClient.http.post("api/v1/admin/categorias") {
            contentType(ContentType.Application.Json)
            setBody(CreateCategoryReqDto(nombre = nombre.trim(), orden = orden))
        }.bodyOrThrow<CategoriaDto>().toDomain()
    }

    suspend fun toggleCategoriaActiva(categoriaId: String, activa: Boolean) {
        ApiClient.http.patch("api/v1/admin/categorias/$categoriaId/activa") {
            contentType(ContentType.Application.Json)
            setBody(ToggleCategoryReqDto(activa = activa))
        }.ensureSuccess()
    }

    suspend fun moderarProducto(productoId: String, estado: EstadoProducto) {
        ApiClient.http.patch("api/v1/admin/productos/$productoId/estado") {
            contentType(ContentType.Application.Json)
            setBody(ModerateProductReqDto(estado = estado.name))
        }.ensureSuccess()
    }

    fun observarCambiosAdminRealtime(): Flow<Unit> = flow {
        while (true) {
            delay(20_000)
            emit(Unit)
        }
    }
}
