package com.unp.emprendepiura.backend.features.chat.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ConversacionDto(
    val id: String,
    @SerialName("comprador_id")
    val compradorId: String,
    @SerialName("emprendimiento_id")
    val emprendimientoId: String,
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
data class MensajeDto(
    val id: String,
    @SerialName("conversacion_id")
    val conversacionId: String,
    @SerialName("remitente_id")
    val remitenteId: String,
    val contenido: String,
    val leido: Boolean = false,
    @SerialName("creado_en")
    val creadoEn: String = ""
)

@Serializable
data class CreateConversationRequest(
    @SerialName("emprendimiento_id")
    val emprendimientoId: String,
    @SerialName("producto_id")
    val productoId: String? = null,
    @SerialName("orden_id")
    val ordenId: String? = null
)

@Serializable
data class SendMessageRequest(
    val contenido: String
)

@Serializable
data class BlockConversationRequest(
    val bloquear: Boolean
)

@Serializable
data class ChatWsEvent(
    val type: String, // "NEW_MESSAGE", "TYPING", "READ"
    @SerialName("conversacion_id")
    val conversacionId: String,
    val mensaje: MensajeDto? = null,
    @SerialName("usuario_id")
    val usuarioId: String? = null,
    val escribiendo: Boolean? = null
)
