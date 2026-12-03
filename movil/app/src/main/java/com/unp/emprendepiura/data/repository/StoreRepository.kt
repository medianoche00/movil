package com.unp.emprendepiura.data.repository

import com.unp.emprendepiura.core.network.ApiClient
import com.unp.emprendepiura.core.network.ApiClient.bodyOrThrow
import com.unp.emprendepiura.core.network.ApiClient.ensureSuccess
import com.unp.emprendepiura.data.dto.EmprendimientoDto
import com.unp.emprendepiura.data.dto.EmprendimientoWriteDto
import com.unp.emprendepiura.data.dto.ProductoDto
import com.unp.emprendepiura.data.dto.ProductoWriteDto
import com.unp.emprendepiura.data.dto.toDomain
import com.unp.emprendepiura.domain.model.Emprendimiento
import com.unp.emprendepiura.domain.model.EstadoProducto
import com.unp.emprendepiura.domain.model.Producto
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.Serializable

/*
 * Archivo: StoreRepository.kt
 * Proposito: Gestion del perfil de emprendimiento del usuario, productos propios y subida de fotos
 *            contra el backend Kotlin/Ktor en AWS EC2 + Amazon S3.
 */
class StoreRepository {

    @Serializable
    private data class ProductStatusPatchDto(val estado: String)

    suspend fun getMiEmprendimiento(usuarioId: String): Emprendimiento? {
        val response = ApiClient.http.get("api/v1/store/me")
        if (response.status == HttpStatusCode.NoContent) return null
        return response.bodyOrThrow<EmprendimientoDto>().toDomain()
    }

    suspend fun registrarOSolicitarTienda(data: EmprendimientoWriteDto): Emprendimiento {
        return ApiClient.http.put("api/v1/store/me") {
            contentType(ContentType.Application.Json)
            setBody(data)
        }.bodyOrThrow<EmprendimientoDto>().toDomain()
    }

    suspend fun cancelarSolicitudPendiente(usuarioId: String) {
        ApiClient.http.delete("api/v1/store/me/solicitud").ensureSuccess()
    }

    fun observarMiEmprendimientoRealtime(usuarioId: String): Flow<Unit> = flow {
        while (true) {
            delay(20_000)
            emit(Unit)
        }
    }

    suspend fun getProductosDeTienda(emprendimientoId: String): List<Producto> {
        return ApiClient.http.get("api/v1/store/me/productos")
            .bodyOrThrow<List<ProductoDto>>()
            .map { it.toDomain() }
    }

    suspend fun crearProducto(data: ProductoWriteDto): Producto {
        return ApiClient.http.post("api/v1/store/me/productos") {
            contentType(ContentType.Application.Json)
            setBody(data)
        }.bodyOrThrow<ProductoDto>().toDomain()
    }

    suspend fun actualizarProducto(productoId: String, data: ProductoWriteDto): Producto {
        return ApiClient.http.put("api/v1/store/me/productos/$productoId") {
            contentType(ContentType.Application.Json)
            setBody(data)
        }.bodyOrThrow<ProductoDto>().toDomain()
    }

    suspend fun cambiarEstadoProducto(productoId: String, estado: EstadoProducto) {
        ApiClient.http.patch("api/v1/store/me/productos/$productoId/estado") {
            contentType(ContentType.Application.Json)
            setBody(ProductStatusPatchDto(estado = estado.name))
        }.ensureSuccess()
    }

    suspend fun subirImagenProducto(emprendimientoId: String, bytes: ByteArray): String {
        return ApiClient.uploadMedia(
            folder = "productos",
            fileName = "${emprendimientoId}_${System.currentTimeMillis()}.jpg",
            bytes = bytes,
            contentType = "image/jpeg"
        )
    }
}
