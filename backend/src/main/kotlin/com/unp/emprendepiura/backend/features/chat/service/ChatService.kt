package com.unp.emprendepiura.backend.features.chat.service

import com.unp.emprendepiura.backend.core.error.BadRequestException
import com.unp.emprendepiura.backend.core.error.ForbiddenException
import com.unp.emprendepiura.backend.core.error.NotFoundException
import com.unp.emprendepiura.backend.features.chat.dto.ChatWsEvent
import com.unp.emprendepiura.backend.features.chat.dto.ConversacionDto
import com.unp.emprendepiura.backend.features.chat.dto.CreateConversationRequest
import com.unp.emprendepiura.backend.features.chat.dto.MensajeDto
import com.unp.emprendepiura.backend.features.chat.repository.ChatRepository
import com.unp.emprendepiura.backend.features.chat.ws.ChatConnectionManager
import com.unp.emprendepiura.backend.features.store.repository.StoreRepository

class ChatService(
    private val chatRepository: ChatRepository,
    private val storeRepository: StoreRepository,
    private val connectionManager: ChatConnectionManager
) {

    suspend fun getOrCreateConversation(buyerId: String, req: CreateConversationRequest): ConversacionDto =
        chatRepository.getOrCreateConversation(buyerId, req)

    suspend fun getMyConversations(userId: String): List<ConversacionDto> {
        val myStoreId = storeRepository.findByOwnerId(userId)?.id
        return chatRepository.listUserConversations(userId, myStoreId)
    }

    suspend fun getMessages(userId: String, conversationId: String): List<MensajeDto> {
        requireParticipant(userId, conversationId)
        return chatRepository.listMessages(conversationId)
    }

    suspend fun sendMessage(userId: String, conversationId: String, content: String): MensajeDto {
        if (content.isBlank()) throw BadRequestException("El mensaje no puede estar vacío.")
        requireParticipant(userId, conversationId)
        val saved = chatRepository.insertMessage(conversationId, userId, content)
        connectionManager.broadcast(
            conversationId,
            ChatWsEvent(type = "NEW_MESSAGE", conversacionId = conversationId, mensaje = saved)
        )
        return saved
    }

    suspend fun markAsRead(userId: String, conversationId: String) {
        requireParticipant(userId, conversationId)
        chatRepository.markAsRead(conversationId, userId)
        connectionManager.broadcast(
            conversationId,
            ChatWsEvent(type = "READ", conversacionId = conversationId, usuarioId = userId)
        )
    }

    suspend fun setBlocked(userId: String, conversationId: String, block: Boolean): ConversacionDto {
        val conv = requireParticipant(userId, conversationId)
        if (!block && conv.bloqueadoPor != null && conv.bloqueadoPor != userId) {
            throw ForbiddenException("Solo quien bloqueó la conversación puede desbloquearla.")
        }
        val blockedBy = if (block) userId else null
        return chatRepository.updateBlockStatus(conversationId, blockedBy)
            ?: throw NotFoundException("Conversación no encontrada.")
    }

    suspend fun deleteConversation(userId: String, conversationId: String) {
        requireParticipant(userId, conversationId)
        chatRepository.deleteConversation(conversationId)
    }

    suspend fun verifyParticipantForWebSocket(userId: String, conversationId: String) {
        requireParticipant(userId, conversationId)
    }

    private suspend fun requireParticipant(userId: String, conversationId: String): ConversacionDto {
        val conv = chatRepository.findConversationById(conversationId)
            ?: throw NotFoundException("Conversación no encontrada.")
        val myStoreId = storeRepository.findByOwnerId(userId)?.id
        if (conv.compradorId != userId && conv.emprendimientoId != myStoreId) {
            throw ForbiddenException("No perteneces a esta conversación.")
        }
        return conv
    }
}
