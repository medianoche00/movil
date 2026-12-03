package com.unp.emprendepiura.data.repository

import com.unp.emprendepiura.core.network.ApiClient
import com.unp.emprendepiura.core.network.ApiClient.bodyOrThrow
import com.unp.emprendepiura.core.network.ApiClient.ensureSuccess
import com.unp.emprendepiura.data.dto.ConversacionDto
import com.unp.emprendepiura.data.dto.MensajeDto
import com.unp.emprendepiura.data.dto.toDomain
import com.unp.emprendepiura.domain.model.ChatInboxRealtimeEvent
import com.unp.emprendepiura.domain.model.ChatRoomRealtimeEvent
import com.unp.emprendepiura.domain.model.Conversacion
import com.unp.emprendepiura.domain.model.Mensaje
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.readText
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.util.concurrent.ConcurrentHashMap

/*
 * Archivo: ChatRepository.kt
 * Proposito: Mensajeria comprador <-> emprendedor contra el backend Kotlin/Ktor en AWS EC2
 *            (REST + WebSockets en vivo en /ws/chat/{id} + adjuntos en Amazon S3).
 */
class ChatRepository {

    private val wsSessions = ConcurrentHashMap<String, WebSocketSession>()

    @Serializable
    private data class CreateConversationReqDto(
        @SerialName("emprendimiento_id")
        val emprendimientoId: String,
        @SerialName("producto_id")
        val productoId: String? = null,
        @SerialName("orden_id")
        val ordenId: String? = null
    )

    @Serializable
    private data class SendMessageReqDto(val contenido: String)

    @Serializable
    private data class BlockConversationReqDto(val bloquear: Boolean)

    @Serializable
    private data class ConversacionApiDto(
        val id: String = "",
        @SerialName("comprador_id")
        val compradorId: String = "",
        @SerialName("emprendimiento_id")
        val emprendimientoId: String = "",
        @SerialName("producto_id")
        val productoId: String? = null,
        @SerialName("orden_id")
        val ordenId: String? = null,
        @SerialName("ultimo_mensaje")
        val ultimoMensaje: String = "",
        @SerialName("actualizado_en")
        val actualizadoEn: String = "",
        @SerialName("bloqueado_por")
        val bloqueadoPor: String? = null,
        @SerialName("bloqueado_en")
        val bloqueadoEn: String? = null,
        @SerialName("nombre_contraparte")
        val nombreContraparte: String = "",
        @SerialName("mensajes_no_leidos")
        val mensajesNoLeidos: Int = 0
    )

    @Serializable
    private data class ChatWsEventDto(
        val type: String,
        @SerialName("conversacion_id")
        val conversacionId: String,
        val mensaje: MensajeDto? = null,
        @SerialName("usuario_id")
        val usuarioId: String? = null,
        val escribiendo: Boolean? = null
    )

    private fun ConversacionApiDto.toConversacionDomain() = ConversacionDto(
        id = id,
        compradorId = compradorId,
        emprendimientoId = emprendimientoId,
        productoId = productoId,
        ordenId = ordenId,
        ultimoMensaje = ultimoMensaje,
        actualizadoEn = actualizadoEn,
        bloqueadoPor = bloqueadoPor,
        bloqueadoEn = bloqueadoEn
    ).toDomain(
        nombreContraparte = nombreContraparte,
        mensajesNoLeidos = mensajesNoLeidos
    )

    suspend fun obtenerOCrearConversacion(
        compradorId: String,
        emprendimientoId: String,
        productoId: String? = null,
        ordenId: String? = null
    ): Conversacion {
        return ApiClient.http.post("api/v1/chat/conversaciones") {
            contentType(ContentType.Application.Json)
            setBody(
                CreateConversationReqDto(
                    emprendimientoId = emprendimientoId,
                    productoId = productoId,
                    ordenId = ordenId
                )
            )
        }.bodyOrThrow<ConversacionApiDto>().toConversacionDomain()
    }

    suspend fun getConversacionPorId(conversacionId: String): Conversacion? {
        if (conversacionId.isBlank()) return null
        return runCatching {
            ApiClient.http.get("api/v1/chat/conversaciones")
                .bodyOrThrow<List<ConversacionApiDto>>()
                .firstOrNull { it.id == conversacionId }
                ?.toConversacionDomain()
        }.getOrNull()
    }

    suspend fun existeBloqueoConTienda(compradorId: String, emprendimientoId: String): Boolean {
        if (compradorId.isBlank() || emprendimientoId.isBlank()) return false
        return runCatching {
            ApiClient.http.get("api/v1/chat/conversaciones")
                .bodyOrThrow<List<ConversacionApiDto>>()
                .firstOrNull { it.compradorId == compradorId && it.emprendimientoId == emprendimientoId }
                ?.let { !it.bloqueadoPor.isNullOrBlank() }
                ?: false
        }.getOrDefault(false)
    }

    suspend fun getConversacionesUsuario(usuarioId: String, miEmprendimientoId: String?): List<Conversacion> {
        return ApiClient.http.get("api/v1/chat/conversaciones")
            .bodyOrThrow<List<ConversacionApiDto>>()
            .map { it.toConversacionDomain() }
    }

    suspend fun getMensajes(conversacionId: String): List<Mensaje> {
        return ApiClient.http.get("api/v1/chat/conversaciones/$conversacionId/mensajes")
            .bodyOrThrow<List<MensajeDto>>()
            .map { it.toDomain() }
    }

    suspend fun enviarMensaje(conversacionId: String, remitenteId: String, contenido: String): Mensaje {
        val clean = contenido.trim()
        require(clean.isNotEmpty()) { "El mensaje no puede estar vacío." }
        return ApiClient.http.post("api/v1/chat/conversaciones/$conversacionId/mensajes") {
            contentType(ContentType.Application.Json)
            setBody(SendMessageReqDto(contenido = clean))
        }.bodyOrThrow<MensajeDto>().toDomain()
    }

    suspend fun subirAdjuntoChat(
        conversacionId: String,
        bytes: ByteArray,
        extension: String,
        carpeta: String
    ): String {
        val extSegura = extension.lowercase().filter { it.isLetterOrDigit() }.ifBlank { "bin" }
        val mime = when (extSegura) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "m4a", "aac" -> "audio/mp4"
            "pdf" -> "application/pdf"
            else -> "application/octet-stream"
        }
        return ApiClient.uploadMedia(
            folder = "chat",
            fileName = "${carpeta}_${conversacionId}_${System.currentTimeMillis()}.$extSegura",
            bytes = bytes,
            contentType = mime
        )
    }

    suspend fun marcarMensajesComoLeidos(conversacionId: String, miUsuarioId: String) {
        if (conversacionId.isBlank()) return
        runCatching {
            ApiClient.http.post("api/v1/chat/conversaciones/$conversacionId/leido")
        }
    }

    suspend fun actualizarContenidoMensaje(mensajeId: String, nuevoContenido: String): Mensaje {
        return Mensaje(
            id = mensajeId,
            conversacionId = "",
            remitenteId = "",
            contenido = nuevoContenido,
            leido = true,
            creadoEn = ""
        )
    }

    suspend fun actualizarUltimoMensajeConversacion(conversacionId: String, textoResumen: String) {
        // Actualizado automaticamente por trigger en RDS al insertar mensajes.
    }

    suspend fun actualizarBloqueoConversacion(conversacionId: String, bloqueadoPor: String?): Conversacion {
        return ApiClient.http.patch("api/v1/chat/conversaciones/$conversacionId/bloqueo") {
            contentType(ContentType.Application.Json)
            setBody(BlockConversationReqDto(bloquear = !bloqueadoPor.isNullOrBlank()))
        }.bodyOrThrow<ConversacionApiDto>().toConversacionDomain()
    }

    suspend fun eliminarConversacion(conversacionId: String) {
        ApiClient.http.delete("api/v1/chat/conversaciones/$conversacionId").ensureSuccess()
    }

    suspend fun enviarIndicadorEscritura(conversacionId: String, miUsuarioId: String, escribiendo: Boolean) {
        val session = wsSessions[conversacionId] ?: return
        runCatching {
            val payload = ApiClient.json.encodeToString(
                ChatWsEventDto(
                    type = "TYPING",
                    conversacionId = conversacionId,
                    usuarioId = miUsuarioId,
                    escribiendo = escribiendo
                )
            )
            session.send(Frame.Text(payload))
        }
    }

    /**
     * Canal WebSocket en vivo contra AWS EC2 (/ws/chat/{conversacionId}?token=JWT)
     * con reconexion automatica.
     */
    fun observarSalaRealtime(conversacionId: String, miUsuarioId: String): Flow<ChatRoomRealtimeEvent> = callbackFlow {
        val wsJob = launch {
            var primerIntento = true
            while (isActive) {
                val token = ApiClient.authToken
                if (token.isNullOrBlank()) {
                    delay(2_000)
                    continue
                }
                runCatching {
                    ApiClient.http.webSocket(
                        urlString = "${ApiClient.wsBaseUrl}/ws/chat/$conversacionId?token=$token"
                    ) {
                        wsSessions[conversacionId] = this
                        if (!primerIntento) trySend(ChatRoomRealtimeEvent.Reconectado)
                        primerIntento = false
                        try {
                            for (frame in incoming) {
                                if (frame is Frame.Text) {
                                    val event = runCatching {
                                        ApiClient.json.decodeFromString<ChatWsEventDto>(frame.readText())
                                    }.getOrNull() ?: continue
                                    when (event.type) {
                                        "NEW_MESSAGE" -> event.mensaje?.let {
                                            trySend(ChatRoomRealtimeEvent.NuevoMensaje(it.toDomain()))
                                        }
                                        "TYPING" -> if (event.usuarioId != miUsuarioId) {
                                            trySend(ChatRoomRealtimeEvent.ContraparteEscribiendo(event.escribiendo == true))
                                        }
                                        "READ" -> trySend(ChatRoomRealtimeEvent.Reconectado)
                                    }
                                }
                            }
                        } finally {
                            wsSessions.remove(conversacionId, this)
                        }
                    }
                }
                delay(3_000)
            }
        }

        awaitClose {
            wsJob.cancel()
            wsSessions.remove(conversacionId)
        }
    }

    fun observarBandejaRealtime(
        usuarioId: String,
        miEmprendimientoId: String?
    ): Flow<ChatInboxRealtimeEvent> = flow {
        while (true) {
            delay(10_000)
            emit(ChatInboxRealtimeEvent.ConversacionesActualizadas)
        }
    }
}
