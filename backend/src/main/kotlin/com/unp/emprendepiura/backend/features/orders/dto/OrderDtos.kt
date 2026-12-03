package com.unp.emprendepiura.backend.features.orders.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OrderItemRequest(
    @SerialName("producto_id")
    val productoId: String,
    val cantidad: Int
)

@Serializable
data class CreateOrderRequest(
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
    val items: List<OrderItemRequest>
)

@Serializable
data class UpdateOrderStatusRequest(
    val estado: String,
    val motivo: String = "",
    @SerialName("resuelto_por")
    val resueltoPor: String = ""
)

@Serializable
data class OrdenItemDto(
    val id: String,
    @SerialName("orden_id")
    val ordenId: String,
    @SerialName("producto_id")
    val productoId: String,
    @SerialName("titulo_snapshot")
    val tituloSnapshot: String,
    @SerialName("precio_unitario")
    val precioUnitario: Double,
    val cantidad: Int,
    val subtotal: Double
)

@Serializable
data class OrdenDto(
    val id: String,
    @SerialName("codigo_orden")
    val codigoOrden: String,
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
    val codigoOperacion: String = "",
    val total: Double,
    val estado: String,
    @SerialName("notas_comprador")
    val notasComprador: String = "",
    @SerialName("motivo_cierre")
    val motivoCierre: String = "",
    @SerialName("resuelto_por")
    val resueltoPor: String = "",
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
