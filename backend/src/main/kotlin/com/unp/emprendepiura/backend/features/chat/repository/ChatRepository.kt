package com.unp.emprendepiura.backend.features.chat.repository

import com.unp.emprendepiura.backend.core.database.DatabaseFactory
import com.unp.emprendepiura.backend.core.database.dbQuery
import com.unp.emprendepiura.backend.core.database.getIsoTimestamp
import com.unp.emprendepiura.backend.core.database.getNullableIsoTimestamp
import com.unp.emprendepiura.backend.core.database.mapRows
import com.unp.emprendepiura.backend.core.database.setNullableUuid
import com.unp.emprendepiura.backend.core.database.toUuidOrThrow
import com.unp.emprendepiura.backend.features.chat.dto.ConversacionDto
import com.unp.emprendepiura.backend.features.chat.dto.CreateConversationRequest
import com.unp.emprendepiura.backend.features.chat.dto.MensajeDto
import java.sql.ResultSet

class ChatRepository(private val db: DatabaseFactory) {

    suspend fun getOrCreateConversation(buyerId: String, req: CreateConversationRequest): ConversacionDto =
        db.dbQuery { conn ->
            val sql = """
                INSERT INTO public.conversaciones (comprador_id, emprendimiento_id, producto_id, orden_id)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (comprador_id, emprendimiento_id) DO UPDATE SET
                    producto_id = COALESCE(EXCLUDED.producto_id, public.conversaciones.producto_id),
                    orden_id    = COALESCE(EXCLUDED.orden_id, public.conversaciones.orden_id)
                RETURNING id, comprador_id, emprendimiento_id, producto_id, orden_id,
                          ultimo_mensaje, actualizado_en, bloqueado_por, bloqueado_en
            """.trimIndent()
            conn.prepareStatement(sql).use { stmt ->
                stmt.setObject(1, buyerId.toUuidOrThrow("comprador_id"))
                stmt.setObject(2, req.emprendimientoId.toUuidOrThrow("emprendimiento_id"))
                stmt.setNullableUuid(3, req.productoId)
                stmt.setNullableUuid(4, req.ordenId)
                stmt.executeQuery().use { rs ->
                    rs.next()
                    rs.toConversacionDto()
                }
            }
        }

    suspend fun findConversationById(conversationId: String): ConversacionDto? = db.dbQuery { conn ->
        val sql = """
            SELECT id, comprador_id, emprendimiento_id, producto_id, orden_id,
                   ultimo_mensaje, actualizado_en, bloqueado_por, bloqueado_en
            FROM public.conversaciones
            WHERE id = ?
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, conversationId.toUuidOrThrow("conversacion_id"))
            stmt.executeQuery().use { rs -> if (rs.next()) rs.toConversacionDto() else null }
        }
    }

    suspend fun listUserConversations(userId: String, myStoreId: String?): List<ConversacionDto> = db.dbQuery { conn ->
        val sql = """
            SELECT c.id, c.comprador_id, c.emprendimiento_id, c.producto_id, c.orden_id,
                   c.ultimo_mensaje, c.actualizado_en, c.bloqueado_por, c.bloqueado_en,
                   CASE
                       WHEN c.comprador_id = ? THEN e.nombre_tienda
                       ELSE u.nombre
                   END AS nombre_contraparte,
                   (
                       SELECT COUNT(*)
                       FROM public.mensajes m
                       WHERE m.conversacion_id = c.id
                         AND m.remitente_id <> ?
                         AND m.leido = FALSE
                   )::INT AS mensajes_no_leidos
            FROM public.conversaciones c
            JOIN public.emprendimientos e ON e.id = c.emprendimiento_id
            JOIN public.usuarios u ON u.id = c.comprador_id
            WHERE c.comprador_id = ? OR (?::uuid IS NOT NULL AND c.emprendimiento_id = ?::uuid)
            ORDER BY c.actualizado_en DESC
        """.trimIndent()
        val userUuid = userId.toUuidOrThrow("usuario_id")
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, userUuid)
            stmt.setObject(2, userUuid)
            stmt.setObject(3, userUuid)
            stmt.setNullableUuid(4, myStoreId)
            stmt.setNullableUuid(5, myStoreId)
            stmt.executeQuery().use { rs ->
                rs.mapRows {
                    it.toConversacionDto(
                        nombreContraparte = it.getString("nombre_contraparte").orEmpty(),
                        unreadCount = it.getInt("mensajes_no_leidos")
                    )
                }
            }
        }
    }

    suspend fun listMessages(conversationId: String): List<MensajeDto> = db.dbQuery { conn ->
        val sql = """
            SELECT id, conversacion_id, remitente_id, contenido, leido, creado_en
            FROM public.mensajes
            WHERE conversacion_id = ?
            ORDER BY creado_en ASC
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, conversationId.toUuidOrThrow("conversacion_id"))
            stmt.executeQuery().use { rs -> rs.mapRows { it.toMensajeDto() } }
        }
    }

    suspend fun insertMessage(conversationId: String, senderId: String, content: String): MensajeDto =
        db.dbQuery { conn ->
            val sql = """
                INSERT INTO public.mensajes (conversacion_id, remitente_id, contenido)
                VALUES (?, ?, ?)
                RETURNING id, conversacion_id, remitente_id, contenido, leido, creado_en
            """.trimIndent()
            conn.prepareStatement(sql).use { stmt ->
                stmt.setObject(1, conversationId.toUuidOrThrow("conversacion_id"))
                stmt.setObject(2, senderId.toUuidOrThrow("remitente_id"))
                stmt.setString(3, content.trim())
                stmt.executeQuery().use { rs ->
                    rs.next()
                    rs.toMensajeDto()
                }
            }
        }

    suspend fun markAsRead(conversationId: String, readerId: String) = db.dbQuery { conn ->
        val sql = """
            UPDATE public.mensajes
            SET leido = TRUE
            WHERE conversacion_id = ? AND remitente_id <> ? AND leido = FALSE
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, conversationId.toUuidOrThrow("conversacion_id"))
            stmt.setObject(2, readerId.toUuidOrThrow("usuario_id"))
            stmt.executeUpdate()
        }
        Unit
    }

    suspend fun updateBlockStatus(conversationId: String, blockedBy: String?): ConversacionDto? = db.dbQuery { conn ->
        val sql = """
            UPDATE public.conversaciones
            SET bloqueado_por = ?,
                bloqueado_en  = CASE WHEN ?::uuid IS NULL THEN NULL ELSE NOW() END
            WHERE id = ?
            RETURNING id, comprador_id, emprendimiento_id, producto_id, orden_id,
                      ultimo_mensaje, actualizado_en, bloqueado_por, bloqueado_en
        """.trimIndent()
        conn.prepareStatement(sql).use { stmt ->
            stmt.setNullableUuid(1, blockedBy)
            stmt.setNullableUuid(2, blockedBy)
            stmt.setObject(3, conversationId.toUuidOrThrow("conversacion_id"))
            stmt.executeQuery().use { rs -> if (rs.next()) rs.toConversacionDto() else null }
        }
    }

    suspend fun deleteConversation(conversationId: String): Boolean = db.dbQuery { conn ->
        conn.prepareStatement("DELETE FROM public.conversaciones WHERE id = ?").use { stmt ->
            stmt.setObject(1, conversationId.toUuidOrThrow("conversacion_id"))
            stmt.executeUpdate() > 0
        }
    }

    private fun ResultSet.toConversacionDto(
        nombreContraparte: String = "",
        unreadCount: Int = 0
    ) = ConversacionDto(
        id = getString("id"),
        compradorId = getString("comprador_id"),
        emprendimientoId = getString("emprendimiento_id"),
        productoId = getString("producto_id"),
        ordenId = getString("orden_id"),
        ultimoMensaje = getString("ultimo_mensaje").orEmpty(),
        actualizadoEn = getIsoTimestamp("actualizado_en"),
        bloqueadoPor = getString("bloqueado_por"),
        bloqueadoEn = getNullableIsoTimestamp("bloqueado_en"),
        nombreContraparte = nombreContraparte,
        mensajesNoLeidos = unreadCount
    )

    private fun ResultSet.toMensajeDto() = MensajeDto(
        id = getString("id"),
        conversacionId = getString("conversacion_id"),
        remitenteId = getString("remitente_id"),
        contenido = getString("contenido"),
        leido = getBoolean("leido"),
        creadoEn = getIsoTimestamp("creado_en")
    )
}
