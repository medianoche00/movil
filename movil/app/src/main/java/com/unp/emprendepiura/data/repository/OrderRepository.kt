package com.unp.emprendepiura.data.repository

import com.unp.emprendepiura.core.network.ApiClient
import com.unp.emprendepiura.core.network.ApiClient.bodyOrThrow
import com.unp.emprendepiura.core.network.ApiClient.ensureSuccess
import com.unp.emprendepiura.data.dto.OrdenDto
import com.unp.emprendepiura.data.dto.OrdenItemDto
import com.unp.emprendepiura.data.dto.toDomain
import com.unp.emprendepiura.domain.model.CartItemLocal
import com.unp.emprendepiura.domain.model.EstadoOrden
import com.unp.emprendepiura.domain.model.MetodoPago
import com.unp.emprendepiura.domain.model.Orden
import com.unp.emprendepiura.domain.model.OrdenRealtimeEvent
import com.unp.emprendepiura.domain.model.TipoEntrega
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
 * Archivo: OrderRepository.kt
 * Proposito: Creacion atomica de ordenes, subida de comprobantes Yape/Plin a Amazon S3
 *            y seguimiento de pedidos contra el backend Kotlin/Ktor en AWS EC2.
 */
class OrderRepository {

    @Serializable
    private data class OrderItemReqDto(
        @SerialName("producto_id")
        val productoId: String,
        val cantidad: Int
    )

    @Serializable
    private data class CreateOrderReqDto(
        @SerialName("emprendimiento_id")
        val emprendimientoId: String,
        @SerialName("tipo_entrega")
        val tipoEntrega: String,
        @SerialName("direccion_o_punto")
        val direccionOPunto: String,
        @SerialName("metodo_pago")
        val metodoPago: String,
        @SerialName("comprobante_url")
        val comprobanteUrl: String? = null,
        @SerialName("codigo_operacion")
        val codigoOperacion: String = "",
        @SerialName("notas_comprador")
        val notasComprador: String = "",
        val items: List<OrderItemReqDto>
    )

    @Serializable
    private data class UpdateOrderStatusReqDto(
        val estado: String,
        val motivo: String = "",
        @SerialName("resuelto_por")
        val resueltoPor: String = ""
    )

    @Serializable
    private data class OrdenApiDto(
        val id: String = "",
        @SerialName("codigo_orden")
        val codigoOrden: String = "",
        @SerialName("comprador_id")
        val compradorId: String,
        @SerialName("emprendimiento_id")
        val emprendimientoId: String,
        @SerialName("tipo_entrega")
        val tipoEntrega: String,
        @SerialName("direccion_o_punto")
        val direccionOPunto: String,
        @SerialName("metodo_pago")
        val metodoPago: String,
        @SerialName("comprobante_url")
        val comprobanteUrl: String? = null,
        @SerialName("codigo_operacion")
        val codigoOperacion: String? = null,
        val total: Double = 0.0,
        val estado: String = "PENDIENTE",
        @SerialName("notas_comprador")
        val notasComprador: String = "",
        @SerialName("motivo_cierre")
        val motivoCierre: String? = null,
        @SerialName("resuelto_por")
        val resueltoPor: String? = null,
        @SerialName("creado_en")
        val creadoEn: String = "",
        @SerialName("actualizado_en")
        val actualizadoEn: String? = null,
        @SerialName("entregado_en")
        val entregadoEn: String? = null,
        @SerialName("cancelado_en")
        val canceladoEn: String? = null,
        @SerialName("nombre_tienda")
        val nombreTienda: String = "",
        @SerialName("nombre_comprador")
        val nombreComprador: String = "",
        val items: List<OrdenItemDto> = emptyList()
    )

    private fun OrdenApiDto.toOrdenDomain(): Orden = OrdenDto(
        id = id,
        codigoOrden = codigoOrden,
        compradorId = compradorId,
        emprendimientoId = emprendimientoId,
        tipoEntrega = tipoEntrega,
        direccionOPunto = direccionOPunto,
        metodoPago = metodoPago,
        comprobanteUrl = comprobanteUrl,
        codigoOperacion = codigoOperacion,
        total = total,
        estado = estado,
        notasComprador = notasComprador,
        motivoCierre = motivoCierre,
        resueltoPor = resueltoPor,
        creadoEn = creadoEn,
        actualizadoEn = actualizadoEn,
        entregadoEn = entregadoEn,
        canceladoEn = canceladoEn
    ).toDomain(
        nombreTienda = nombreTienda,
        nombreComprador = nombreComprador,
        items = items.map { it.toDomain() }
    )

    suspend fun subirComprobantePago(compradorId: String, imageBytes: ByteArray): String {
        return ApiClient.uploadMedia(
            folder = "comprobantes",
            fileName = "${compradorId}_${System.currentTimeMillis()}.jpg",
            bytes = imageBytes,
            contentType = "image/jpeg"
        )
    }

    suspend fun crearOrdenAtomica(
        compradorId: String,
        emprendimientoId: String,
        tipoEntrega: TipoEntrega,
        direccionOPunto: String,
        metodoPago: MetodoPago,
        comprobanteUrl: String?,
        codigoOperacion: String,
        notas: String,
        items: List<CartItemLocal>
    ): String {
        val created = ApiClient.http.post("api/v1/orders") {
            contentType(ContentType.Application.Json)
            setBody(
                CreateOrderReqDto(
                    emprendimientoId = emprendimientoId,
                    tipoEntrega = tipoEntrega.name,
                    direccionOPunto = direccionOPunto.trim(),
                    metodoPago = metodoPago.name,
                    comprobanteUrl = comprobanteUrl,
                    codigoOperacion = codigoOperacion.trim(),
                    notasComprador = notas.trim(),
                    items = items.map { OrderItemReqDto(it.producto.id, it.cantidad) }
                )
            )
        }.bodyOrThrow<OrdenApiDto>()
        return created.id
    }

    suspend fun getOrdenesComprador(compradorId: String): List<Orden> {
        return ApiClient.http.get("api/v1/orders/mis-compras")
            .bodyOrThrow<List<OrdenApiDto>>()
            .map { it.toOrdenDomain() }
    }

    suspend fun getOrdenesEmprendimiento(emprendimientoId: String): List<Orden> {
        return ApiClient.http.get("api/v1/orders/mi-tienda")
            .bodyOrThrow<List<OrdenApiDto>>()
            .map { it.toOrdenDomain() }
    }

    suspend fun actualizarEstadoOrden(
        ordenId: String,
        nuevoEstado: EstadoOrden,
        motivo: String = "",
        resueltoPor: String = ""
    ) {
        ApiClient.http.patch("api/v1/orders/$ordenId/estado") {
            contentType(ContentType.Application.Json)
            setBody(
                UpdateOrderStatusReqDto(
                    estado = nuevoEstado.name,
                    motivo = motivo.trim(),
                    resueltoPor = resueltoPor.trim()
                )
            )
        }.ensureSuccess()
    }

    fun observarOrdenesRealtime(
        compradorId: String,
        miEmprendimientoId: String?
    ): Flow<OrdenRealtimeEvent> = flow {
        while (true) {
            delay(15_000)
            emit(OrdenRealtimeEvent.Reconectado)
        }
    }
}
