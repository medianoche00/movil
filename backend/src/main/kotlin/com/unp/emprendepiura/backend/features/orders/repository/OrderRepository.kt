package com.unp.emprendepiura.backend.features.orders.repository

import com.unp.emprendepiura.backend.core.database.DatabaseFactory
import com.unp.emprendepiura.backend.core.database.dbQuery
import com.unp.emprendepiura.backend.core.database.getIsoTimestamp
import com.unp.emprendepiura.backend.core.database.getNullableIsoTimestamp
import com.unp.emprendepiura.backend.core.database.mapRows
import com.unp.emprendepiura.backend.core.database.toUuidOrThrow
import com.unp.emprendepiura.backend.core.plugins.AppJson
import com.unp.emprendepiura.backend.features.orders.dto.CreateOrderRequest
import com.unp.emprendepiura.backend.features.orders.dto.OrdenDto
import com.unp.emprendepiura.backend.features.orders.dto.OrdenItemDto
import kotlinx.serialization.encodeToString
import java.sql.Connection
import java.sql.ResultSet
import java.util.UUID

class OrderRepository(private val db: DatabaseFactory) {

    suspend fun createOrderAtomic(buyerId: String, req: CreateOrderRequest): OrdenDto = db.dbQuery { conn ->
        val itemsJson = AppJson.encodeToString(req.items)
        val sql = """
            SELECT public.crear_orden_con_stock(
                ?::uuid, ?::uuid, ?, ?, ?, ?, ?, ?, ?::jsonb
            ) AS orden_id
        """.trimIndent()
        val orderId = conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, buyerId.toUuidOrThrow("comprador_id"))
            stmt.setObject(2, req.emprendimientoId.toUuidOrThrow("emprendimiento_id"))
            stmt.setString(3, req.tipoEntrega)
            stmt.setString(4, req.direccionOPunto.trim())
            stmt.setString(5, req.metodoPago)
            stmt.setString(6, req.comprobanteUrl)
            stmt.setString(7, req.codigoOperacion.trim())
            stmt.setString(8, req.notasComprador.trim())
            stmt.setString(9, itemsJson)
            stmt.executeQuery().use { rs ->
                rs.next()
                rs.getString("orden_id")
            }
        }
        findOrderByIdInternal(conn, orderId)!!
    }

    suspend fun findById(orderId: String): OrdenDto? = db.dbQuery { conn ->
        findOrderByIdInternal(conn, orderId)
    }

    suspend fun listByBuyer(buyerId: String): List<OrdenDto> = db.dbQuery { conn ->
        val sql = """
            SELECT o.*, e.nombre_tienda, u.nombre AS nombre_comprador
            FROM public.ordenes o
            JOIN public.emprendimientos e ON e.id = o.emprendimiento_id
            JOIN public.usuarios u ON u.id = o.comprador_id
            WHERE o.comprador_id = ?
            ORDER BY o.creado_en DESC
        """.trimIndent()
        val orders = conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, buyerId.toUuidOrThrow("comprador_id"))
            stmt.executeQuery().use { rs -> rs.mapRows { it.toOrdenDto() } }
        }
        hydrateItems(conn, orders)
    }

    suspend fun listByStore(storeId: String): List<OrdenDto> = db.dbQuery { conn ->
        val sql = """
            SELECT o.*, e.nombre_tienda, u.nombre AS nombre_comprador
            FROM public.ordenes o
            JOIN public.emprendimientos e ON e.id = o.emprendimiento_id
            JOIN public.usuarios u ON u.id = o.comprador_id
            WHERE o.emprendimiento_id = ?
            ORDER BY o.creado_en DESC
        """.trimIndent()
        val orders = conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, storeId.toUuidOrThrow("emprendimiento_id"))
            stmt.executeQuery().use { rs -> rs.mapRows { it.toOrdenDto() } }
        }
        hydrateItems(conn, orders)
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: String,
        reason: String,
        resolvedBy: String
    ): OrdenDto = db.dbQuery { conn ->
        val sql = "SELECT public.actualizar_estado_orden(?::uuid, ?, ?, ?)"
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, orderId.toUuidOrThrow("orden_id"))
            stmt.setString(2, newStatus)
            stmt.setString(3, reason.trim())
            stmt.setString(4, resolvedBy.trim())
            stmt.execute()
        }
        findOrderByIdInternal(conn, orderId)!!
    }

    private fun findOrderByIdInternal(conn: Connection, orderId: String): OrdenDto? {
        val sql = """
            SELECT o.*, e.nombre_tienda, u.nombre AS nombre_comprador
            FROM public.ordenes o
            JOIN public.emprendimientos e ON e.id = o.emprendimiento_id
            JOIN public.usuarios u ON u.id = o.comprador_id
            WHERE o.id = ?
        """.trimIndent()
        val order = conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, orderId.toUuidOrThrow("orden_id"))
            stmt.executeQuery().use { rs -> if (rs.next()) rs.toOrdenDto() else null }
        } ?: return null
        return hydrateItems(conn, listOf(order)).first()
    }

    private fun hydrateItems(conn: Connection, orders: List<OrdenDto>): List<OrdenDto> {
        if (orders.isEmpty()) return emptyList()
        val uuids = orders.map { UUID.fromString(it.id) }.toTypedArray()
        val sql = """
            SELECT id, orden_id, producto_id, titulo_snapshot, precio_unitario, cantidad, subtotal
            FROM public.orden_items
            WHERE orden_id = ANY(?)
        """.trimIndent()
        val itemsByOrder = conn.prepareStatement(sql).use { stmt ->
            stmt.setArray(1, conn.createArrayOf("uuid", uuids))
            stmt.executeQuery().use { rs ->
                rs.mapRows { it.toOrdenItemDto() }.groupBy { it.ordenId }
            }
        }
        return orders.map { it.copy(items = itemsByOrder[it.id].orEmpty()) }
    }

    private fun ResultSet.toOrdenDto() = OrdenDto(
        id = getString("id"),
        codigoOrden = getString("codigo_orden"),
        compradorId = getString("comprador_id"),
        emprendimientoId = getString("emprendimiento_id"),
        tipoEntrega = getString("tipo_entrega"),
        direccionOPunto = getString("direccion_o_punto"),
        metodoPago = getString("metodo_pago"),
        comprobanteUrl = getString("comprobante_url"),
        codigoOperacion = getString("codigo_operacion").orEmpty(),
        total = getDouble("total"),
        estado = getString("estado"),
        notasComprador = getString("notas_comprador").orEmpty(),
        motivoCierre = getString("motivo_cierre").orEmpty(),
        resueltoPor = getString("resuelto_por").orEmpty(),
        creadoEn = getIsoTimestamp("creado_en"),
        actualizadoEn = getNullableIsoTimestamp("actualizado_en"),
        entregadoEn = getNullableIsoTimestamp("entregado_en"),
        canceladoEn = getNullableIsoTimestamp("cancelado_en"),
        nombreTienda = getString("nombre_tienda").orEmpty(),
        nombreComprador = getString("nombre_comprador").orEmpty()
    )

    private fun ResultSet.toOrdenItemDto() = OrdenItemDto(
        id = getString("id"),
        ordenId = getString("orden_id"),
        productoId = getString("producto_id"),
        tituloSnapshot = getString("titulo_snapshot"),
        precioUnitario = getDouble("precio_unitario"),
        cantidad = getInt("cantidad"),
        subtotal = getDouble("subtotal")
    )
}
