package com.example.smartchat.data.repository

import com.example.smartchat.data.local.TokenDataStore
import com.example.smartchat.data.local.dao.ConversationDao
import com.example.smartchat.data.local.dao.MessageDao
import com.example.smartchat.data.local.entity.MessageEntity
import com.example.smartchat.data.mapper.toDomain
import com.example.smartchat.data.mapper.toEntity
import com.example.smartchat.data.remote.api.ChatApi
import com.example.smartchat.data.remote.dto.SendMessageRequest
import com.example.smartchat.data.remote.websocket.ChatWebSocketClient
import com.example.smartchat.domain.model.ChatMessage
import com.example.smartchat.domain.model.Conversation
import com.example.smartchat.domain.model.MessageStatus
import com.example.smartchat.domain.repository.ChatRepository
import com.example.smartchat.util.Resource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val chatApi: ChatApi,
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val tokenDataStore: TokenDataStore,
    private val webSocketClient: ChatWebSocketClient
) : ChatRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        // Disabled local websocket connection to prevent "host IP" errors
        /*
        scope.launch {
            webSocketClient.incomingMessages.collect { dto ->
                val userId = tokenDataStore.userId.first().orEmpty()
                messageDao.insert(dto.toEntity(userId))
            }
        }
        */
    }

    override fun observeConversations(): Flow<List<Conversation>> =
        conversationDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        messageDao.observeByConversation(conversationId).map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun refreshConversations(): Resource<Unit> = runCatching {
        val conversations = chatApi.getConversations()
        conversationDao.insertAll(conversations.map { it.toEntity() })
    }.fold(
        onSuccess = { Resource.Success(Unit) },
        onFailure = { Resource.Error(it.message ?: "Failed to load conversations", it) }
    )

    override suspend fun refreshMessages(conversationId: String): Resource<Unit> = runCatching {
        val userId = tokenDataStore.userId.first().orEmpty()
        val messages = chatApi.getMessages(conversationId)
        messageDao.deleteByConversation(conversationId)
        messageDao.insertAll(messages.map { it.toEntity(userId) })
    }.fold(
        onSuccess = { Resource.Success(Unit) },
        onFailure = { Resource.Error(it.message ?: "Failed to load messages", it) }
    )

    override suspend fun sendMessage(conversationId: String, content: String): Resource<ChatMessage> {
        val userId = tokenDataStore.userId.first().orEmpty()
        val localId = UUID.randomUUID().toString()
        val pending = MessageEntity(
            id = localId,
            conversationId = conversationId,
            senderId = userId,
            content = content,
            sentAt = System.currentTimeMillis(),
            isFromMe = true,
            status = MessageStatus.SENDING.name
        )
        messageDao.insert(pending)

        return runCatching {
            val response = chatApi.sendMessage(conversationId, SendMessageRequest(content = content))
            val entity = response.toEntity(userId)
            messageDao.insert(entity)
            entity.toDomain()
        }.fold(
            onSuccess = { Resource.Success(it) },
            onFailure = {
                messageDao.insert(pending.copy(status = MessageStatus.FAILED.name))
                Resource.Error(it.message ?: "Failed to send message", it)
            }
        )
    }

    override suspend fun sendMediaMessage(
        conversationId: String,
        content: String?,
        mediaUrl: String,
        mediaType: String,
        mimeType: String
    ): Resource<ChatMessage> {
        val userId = tokenDataStore.userId.first().orEmpty()
        val localId = UUID.randomUUID().toString()
        val pending = MessageEntity(
            id = localId,
            conversationId = conversationId,
            senderId = userId,
            content = content.orEmpty(),
            sentAt = System.currentTimeMillis(),
            isFromMe = true,
            status = MessageStatus.SENDING.name,
            mediaUrl = mediaUrl,
            mediaType = mediaType,
            mimeType = mimeType
        )
        messageDao.insert(pending)

        return runCatching {
            val response = chatApi.sendMessage(
                conversationId,
                SendMessageRequest(
                    content = content,
                    mediaUrl = mediaUrl,
                    mediaType = mediaType,
                    mimeType = mimeType
                )
            )
            val entity = response.toEntity(userId)
            messageDao.insert(entity)
            entity.toDomain()
        }.fold(
            onSuccess = { Resource.Success(it) },
            onFailure = {
                messageDao.insert(pending.copy(status = MessageStatus.FAILED.name))
                Resource.Error(it.message ?: "Failed to send media message", it)
            }
        )
    }

    override suspend fun createConversation(
        participantIds: List<String>,
        title: String
    ): Resource<Conversation> = runCatching {
        val conversation = chatApi.createConversation(
            com.example.smartchat.data.remote.dto.CreateConversationRequest(participantIds, title)
        )
        val entity = conversation.toEntity()
        conversationDao.insert(entity)
        entity.toDomain()
    }.fold(
        onSuccess = { Resource.Success(it) },
        onFailure = { Resource.Error(it.message ?: "Failed to create conversation", it) }
    )

    override suspend fun markAsRead(conversationId: String): Resource<Unit> = runCatching {
        chatApi.markAsRead(conversationId)
        conversationDao.clearUnread(conversationId)
    }.fold(
        onSuccess = { Resource.Success(Unit) },
        onFailure = { Resource.Error(it.message ?: "Failed to mark as read", it) }
    )

    override fun connectWebSocket() {
        // Disabled to prevent localhost connection errors
    }

    override fun disconnectWebSocket() {
        // Disabled
    }
}
