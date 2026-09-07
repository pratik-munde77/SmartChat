package com.example.smartchat.data.repository

import com.example.smartchat.data.local.TokenDataStore
import com.example.smartchat.data.local.dao.ConversationDao
import com.example.smartchat.data.local.dao.MessageDao
import com.example.smartchat.data.local.entity.MessageEntity
import com.example.smartchat.data.mapper.toDomain
import com.example.smartchat.data.mapper.toEntity
import com.example.smartchat.data.remote.api.ChatApi
import com.example.smartchat.domain.model.ChatMessage
import com.example.smartchat.domain.model.Conversation
import com.example.smartchat.domain.model.MessageStatus
import com.example.smartchat.domain.repository.ChatRepository
import com.example.smartchat.util.Resource
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val tokenDataStore: TokenDataStore
) : ChatRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun observeConversations(): Flow<List<Conversation>> = callbackFlow {
        val userId = tokenDataStore.userId.first().orEmpty()
        val ref = database.getReference("user_conversations").child(userId)
        
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                scope.launch {
                    val conversations = snapshot.children.mapNotNull { child ->
                        val convId = child.key ?: return@mapNotNull null
                        val convSnapshot = database.getReference("conversations").child(convId).get().await()
                        Conversation(
                            id = convId,
                            title = convSnapshot.child("title").getValue(String::class.java) ?: "Chat",
                            participantIds = convSnapshot.child("participantIds").children.mapNotNull { it.key },
                            lastMessagePreview = convSnapshot.child("lastMessage").getValue(String::class.java),
                            lastMessageAt = convSnapshot.child("updatedAt").getValue(Long::class.java),
                            unreadCount = 0
                        )
                    }
                    trySend(conversations)
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = callbackFlow {
        val userId = tokenDataStore.userId.first().orEmpty()
        val ref = database.getReference("messages").child(conversationId)
        
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val messages = snapshot.children.mapNotNull { child ->
                    val senderId = child.child("senderId").getValue(String::class.java) ?: ""
                    ChatMessage(
                        id = child.key ?: "",
                        conversationId = conversationId,
                        senderId = senderId,
                        content = child.child("content").getValue(String::class.java) ?: "",
                        sentAt = child.child("sentAt").getValue(Long::class.java) ?: 0L,
                        isFromMe = senderId == userId,
                        status = MessageStatus.SENT
                    )
                }
                trySend(messages)
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    override suspend fun refreshConversations(): Resource<Unit> = Resource.Success(Unit)
    override suspend fun refreshMessages(conversationId: String): Resource<Unit> = Resource.Success(Unit)

    override suspend fun sendMessage(conversationId: String, content: String): Resource<ChatMessage> = runCatching {
        val userId = tokenDataStore.userId.first().orEmpty()
        val messageId = database.getReference("messages").child(conversationId).push().key ?: UUID.randomUUID().toString()
        
        val messageMap = mapOf(
            "senderId" to userId,
            "content" to content,
            "sentAt" to System.currentTimeMillis()
        )
        
        database.getReference("messages").child(conversationId).child(messageId).setValue(messageMap).await()
        database.getReference("conversations").child(conversationId).child("lastMessage").setValue(content).await()
        database.getReference("conversations").child(conversationId).child("updatedAt").setValue(System.currentTimeMillis()).await()
        
        ChatMessage(messageId, conversationId, userId, content, System.currentTimeMillis(), true, MessageStatus.SENT)
    }.fold(
        onSuccess = { Resource.Success(it) },
        onFailure = { Resource.Error(it.message ?: "Failed to send") }
    )

    override suspend fun createConversation(participantIds: List<String>, title: String): Resource<Conversation> = runCatching {
        val currentUserId = tokenDataStore.userId.first().orEmpty()
        val allParticipants = (participantIds + currentUserId).distinct()
        val conversationId = database.getReference("conversations").push().key ?: UUID.randomUUID().toString()
        
        val conversationMap = mapOf(
            "id" to conversationId,
            "title" to title,
            "updatedAt" to System.currentTimeMillis()
        )
        
        database.getReference("conversations").child(conversationId).setValue(conversationMap).await()
        
        // Link participants to the conversation
        allParticipants.forEach { uid ->
            database.getReference("conversations").child(conversationId).child("participantIds").child(uid).setValue(true).await()
            database.getReference("user_conversations").child(uid).child(conversationId).setValue(true).await()
        }
        
        Conversation(conversationId, title, allParticipants, null, System.currentTimeMillis())
    }.fold(
        onSuccess = { Resource.Success(it) },
        onFailure = { Resource.Error(it.message ?: "Failed to create chat") }
    )

    override suspend fun sendMediaMessage(
        conversationId: String,
        content: String?,
        mediaUrl: String,
        mediaType: String,
        mimeType: String
    ): Resource<ChatMessage> = runCatching {
        val userId = tokenDataStore.userId.first().orEmpty()
        val messageId = database.getReference("messages").child(conversationId).push().key ?: UUID.randomUUID().toString()
        
        val messageMap = mutableMapOf<String, Any>(
            "senderId" to userId,
            "content" to (content ?: ""),
            "sentAt" to System.currentTimeMillis(),
            "mediaUrl" to mediaUrl,
            "mediaType" to mediaType,
            "mimeType" to mimeType
        )
        
        database.getReference("messages").child(conversationId).child(messageId).setValue(messageMap).await()
        
        val previewText = content ?: when (mediaType) {
            "IMAGE" -> "Photo"
            "VIDEO" -> "Video"
            "AUDIO" -> "Audio"
            else -> "Media"
        }
        
        database.getReference("conversations").child(conversationId).child("lastMessage").setValue(previewText).await()
        database.getReference("conversations").child(conversationId).child("updatedAt").setValue(System.currentTimeMillis()).await()
        
        ChatMessage(
            id = messageId,
            conversationId = conversationId,
            senderId = userId,
            content = content ?: "",
            sentAt = System.currentTimeMillis(),
            isFromMe = true,
            status = MessageStatus.SENT,
            mediaUrl = mediaUrl,
            mediaType = com.example.smartchat.domain.model.MessageType.valueOf(mediaType),
            mimeType = mimeType
        )
    }.fold(
        onSuccess = { Resource.Success(it) },
        onFailure = { Resource.Error(it.message ?: "Failed to send media message") }
    )
    override suspend fun markAsRead(conversationId: String): Resource<Unit> = Resource.Success(Unit)
    override fun connectWebSocket() {}
    override fun disconnectWebSocket() {}
}
