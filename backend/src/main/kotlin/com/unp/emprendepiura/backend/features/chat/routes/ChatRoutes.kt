package com.unp.emprendepiura.backend.features.chat.routes

import com.unp.emprendepiura.backend.core.error.BadRequestException
import com.unp.emprendepiura.backend.core.plugins.AppJson
import com.unp.emprendepiura.backend.core.security.JwtService
import com.unp.emprendepiura.backend.core.security.authenticatedUser
import com.unp.emprendepiura.backend.features.chat.dto.BlockConversationRequest
import com.unp.emprendepiura.backend.features.chat.dto.ChatWsEvent
import com.unp.emprendepiura.backend.features.chat.dto.CreateConversationRequest
import com.unp.emprendepiura.backend.features.chat.dto.SendMessageRequest
import com.unp.emprendepiura.backend.features.chat.service.ChatService
import com.unp.emprendepiura.backend.features.chat.ws.ChatConnectionManager
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText

fun Route.chatRoutes(
    chatService: ChatService,
    connectionManager: ChatConnectionManager,
    jwtService: JwtService
) {
    authenticate(JwtService.AUTH_JWT) {
        route("/api/v1/chat") {
            get("/conversaciones") {
                val user = call.authenticatedUser()
                call.respond(HttpStatusCode.OK, chatService.getMyConversations(user.userId))
            }

            post("/conversaciones") {
                val user = call.authenticatedUser()
                val req = call.receive<CreateConversationRequest>()
                call.respond(HttpStatusCode.OK, chatService.getOrCreateConversation(user.userId, req))
            }

            get("/conversaciones/{id}/mensajes") {
                val user = call.authenticatedUser()
                val id = call.parameters["id"] ?: throw BadRequestException("Falta el id de conversación.")
                call.respond(HttpStatusCode.OK, chatService.getMessages(user.userId, id))
            }

            post("/conversaciones/{id}/mensajes") {
                val user = call.authenticatedUser()
                val id = call.parameters["id"] ?: throw BadRequestException("Falta el id de conversación.")
                val req = call.receive<SendMessageRequest>()
                call.respond(HttpStatusCode.Created, chatService.sendMessage(user.userId, id, req.contenido))
            }

            post("/conversaciones/{id}/leido") {
                val user = call.authenticatedUser()
                val id = call.parameters["id"] ?: throw BadRequestException("Falta el id de conversación.")
                chatService.markAsRead(user.userId, id)
                call.respond(HttpStatusCode.NoContent)
            }

            patch("/conversaciones/{id}/bloqueo") {
                val user = call.authenticatedUser()
                val id = call.parameters["id"] ?: throw BadRequestException("Falta el id de conversación.")
                val req = call.receive<BlockConversationRequest>()
                call.respond(HttpStatusCode.OK, chatService.setBlocked(user.userId, id, req.bloquear))
            }

            delete("/conversaciones/{id}") {
                val user = call.authenticatedUser()
                val id = call.parameters["id"] ?: throw BadRequestException("Falta el id de conversación.")
                chatService.deleteConversation(user.userId, id)
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }

    // WebSocket en vivo: ws://<host>:8080/ws/chat/{conversacionId}?token=<JWT>
    webSocket("/ws/chat/{conversacionId}") {
        val conversationId = call.parameters["conversacionId"]
        val token = call.request.queryParameters["token"]
            ?: call.request.headers["Authorization"]?.removePrefix("Bearer ")?.trim()

        if (conversationId.isNullOrBlank() || token.isNullOrBlank()) {
            close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Faltan parámetros de conexión."))
            return@webSocket
        }

        val userId = runCatching {
            jwtService.verifier.verify(token).getClaim(JwtService.CLAIM_USER_ID).asString()
        }.getOrNull()

        if (userId.isNullOrBlank()) {
            close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Token inválido."))
            return@webSocket
        }

        val allowed = runCatching { chatService.verifyParticipantForWebSocket(userId, conversationId) }.isSuccess
        if (!allowed) {
            close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Sin acceso a la conversación."))
            return@webSocket
        }

        connectionManager.join(conversationId, this)
        try {
            for (frame in incoming) {
                if (frame is Frame.Text) {
                    val incomingEvent = runCatching {
                        AppJson.decodeFromString<ChatWsEvent>(frame.readText())
                    }.getOrNull()
                    if (incomingEvent?.type == "TYPING") {
                        connectionManager.broadcast(
                            conversationId,
                            ChatWsEvent(
                                type = "TYPING",
                                conversacionId = conversationId,
                                usuarioId = userId,
                                escribiendo = incomingEvent.escribiendo ?: false
                            )
                        )
                    }
                }
            }
        } finally {
            connectionManager.leave(conversationId, this)
        }
    }
}
