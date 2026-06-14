package com.example.smartchat.domain.repository

import com.example.smartchat.domain.model.ChatMessage
import com.example.smartchat.domain.model.Conversation
import com.example.smartchat.util.Resource
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun observeConversations(): Flow<List<Conversation>>
    fun observeMessages(conversationId: String): Flow<List<ChatMessage>>

    suspend fun refreshConversations(): Resource<Unit>
    suspend fun refreshMessages(conversationId: String): Resource<Unit>
    suspend fun sendMessage(conversationId: String, content: String): Resource<ChatMessage>
    suspend fun sendMediaMessage(
        conversationId: String,
        content: String?,
        mediaUrl: String,
        mediaType: String,
        mimeType: String
    ): Resource<ChatMessage>
    suspend fun createConversation(participantIds: List<String>, title: String): Resource<Conversation>
    suspend fun markAsRead(conversationId: String): Resource<Unit>

    fun connectWebSocket()
    fun disconnectWebSocket()
}
