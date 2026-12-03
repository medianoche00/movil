package com.unp.emprendepiura.backend.features.chat.ws

import com.unp.emprendepiura.backend.core.plugins.AppJson
import com.unp.emprendepiura.backend.features.chat.dto.ChatWsEvent
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import kotlinx.serialization.encodeToString
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Hub de WebSockets por conversacion. Reemplaza a Supabase Realtime
 * para mensajes en vivo e indicador de "escribiendo...".
 */
class ChatConnectionManager {

    private val rooms = ConcurrentHashMap<String, CopyOnWriteArraySet<WebSocketSession>>()

    fun join(conversationId: String, session: WebSocketSession) {
        rooms.computeIfAbsent(conversationId) { CopyOnWriteArraySet() }.add(session)
    }

    fun leave(conversationId: String, session: WebSocketSession) {
        rooms[conversationId]?.remove(session)
        if (rooms[conversationId]?.isEmpty() == true) {
            rooms.remove(conversationId)
        }
    }

    suspend fun broadcast(conversationId: String, event: ChatWsEvent) {
        val sessions = rooms[conversationId] ?: return
        val payload = AppJson.encodeToString(event)
        val deadSessions = mutableListOf<WebSocketSession>()
        for (session in sessions) {
            runCatching {
                session.send(Frame.Text(payload))
            }.onFailure {
                deadSessions += session
            }
        }
        deadSessions.forEach { sessions.remove(it) }
    }
}
