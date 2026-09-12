package com.example.smartchat.domain.repository

import com.example.smartchat.domain.model.ChatMessage
import com.example.smartchat.domain.model.Conversation
import com.example.smartchat.util.Resource
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun observeConversations(): Flow<List<Conversation>>
    fun observeMessages(conversationId: String, limit: Int = 100, beforeTimestamp: Long? = null, beforeId: String? = null): Flow<List<ChatMessage>>
    val errors: kotlinx.coroutines.flow.StateFlow<String?>
    fun observeParticipant(conversationId: String): Flow<com.example.smartchat.domain.model.User?>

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
    suspend fun markAsRead(conversationId: String, messageIds: List<String> = emptyList()): Resource<Unit>
}
