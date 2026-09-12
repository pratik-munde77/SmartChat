package com.example.smartchat.data.repository

import com.example.smartchat.data.local.dao.ConversationDao
import com.example.smartchat.data.local.dao.MessageDao
import com.example.smartchat.data.local.entity.ConversationEntity
import com.example.smartchat.data.local.entity.MessageEntity
import com.example.smartchat.data.mapper.toDomain
import com.example.smartchat.domain.model.*
import com.example.smartchat.domain.repository.ChatRepository
import com.example.smartchat.util.Resource
import com.example.smartchat.util.safeRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.suspendCancellableCoroutine
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val auth: FirebaseAuth,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context
) : ChatRepository {
    private val _error = MutableStateFlow<String?>(null)
    private val syncMutex = kotlinx.coroutines.sync.Mutex()
    // Application-lifetime synchronization, also resumed by WorkManager after process death.
    private val syncScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    override val errors: StateFlow<String?> = _error.asStateFlow()
    private fun uid() = requireNotNull(auth.currentUser?.uid) { "Please sign in again" }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observeParticipant(conversationId: String): Flow<User?> =
        database.getReference("conversations").child(conversationId).snapshots().flatMapLatest { conversation ->
            val other = conversation.child("participantIds").children.mapNotNull { it.key }.firstOrNull { it != auth.currentUser?.uid }
            if (other == null) flowOf(null) else combine(
                database.getReference("users").child(other).snapshots(),
                database.getReference("presence").child(other).snapshots()
            ) { user, presence ->
                if (!user.exists()) null else User(other, "", user.child("displayName").getValue(String::class.java) ?: "User",
                    user.child("avatarUrl").getValue(String::class.java), user.child("status").getValue(String::class.java),
                    presence.child("connections").hasChildren(), presence.child("lastActive").getValue(Long::class.java))
            }
        }.catch { emit(null) }

    private fun Query.snapshots(): Flow<DataSnapshot> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) { trySend(snapshot) }
            override fun onCancelled(error: DatabaseError) {
                _error.value = "Unable to synchronize chats. Check your connection and access."
                close(error.toException())
            }
        }
        addValueEventListener(listener)
        awaitClose { removeEventListener(listener) }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observeConversations(): Flow<List<Conversation>> = channelFlow {
        val owner = uid()
        launch { conversationDao.observeAll(owner).collect { send(it.map(ConversationEntity::toDomain)) } }
        database.getReference("user_conversations").child(owner).orderByValue().limitToLast(100).snapshots()
            .flatMapLatest { index ->
                val ids = index.children.mapNotNull { it.key }
                if (ids.isEmpty()) flowOf(emptyList()) else combine(ids.map { id ->
                    database.getReference("conversations").child(id).snapshots().map { snapshot ->
                        val other = snapshot.child("participantIds").children.mapNotNull { it.key }.firstOrNull { it != owner }
                        val profile = snapshot.child("profiles").child(other ?: owner)
                        ConversationEntity(id, profile.child("displayName").getValue(String::class.java) ?: "Chat",
                            snapshot.child("participantIds").children.mapNotNull { it.key }.joinToString(","),
                            snapshot.child("lastMessage").getValue(String::class.java),
                            snapshot.child("updatedAt").getValue(Long::class.java),
                            snapshot.child("unread").child(owner).childrenCount.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                            profile.child("avatarUrl").getValue(String::class.java), owner)
                    }
                }) { it.toList() }
            }.catch { _error.value = "Unable to synchronize conversations. Tap refresh to retry." }
            .collect { conversations ->
                if (auth.currentUser?.uid == owner) {
                    conversationDao.replaceOwner(owner, conversations)
                    send(conversations.sortedWith(compareByDescending<ConversationEntity> { it.lastMessageAt }.thenByDescending { it.id })
                        .map(ConversationEntity::toDomain))
                    _error.value = null
                }
            }
    }

    override fun observeMessages(conversationId: String, limit: Int, beforeTimestamp: Long?, beforeId: String?): Flow<List<ChatMessage>> = channelFlow {
        val owner = uid()
        launch { messageDao.observeByConversation(conversationId, owner, limit, beforeTimestamp, beforeId).collect { send(it.map(MessageEntity::toDomain)) } }
        val query = database.getReference("messages").child(conversationId).orderByChild("sentAt")
        (if (beforeTimestamp != null) query.endBefore(beforeTimestamp.toDouble(), beforeId) else query).limitToLast(limit)
            .snapshots().catch { _error.value = "Unable to synchronize messages. Reopen the chat to retry." }
            .collect { snapshot ->
                val entities = snapshot.children.mapNotNull { child ->
                    val sender = child.child("senderId").getValue(String::class.java) ?: return@mapNotNull null
                    MessageEntity(child.key ?: return@mapNotNull null, conversationId, sender,
                        child.child("content").getValue(String::class.java).orEmpty(),
                        child.child("sentAt").getValue(Long::class.java) ?: 0L, sender == owner,
                        child.child("status").getValue(String::class.java) ?: "SENT",
                        child.child("mediaUrl").getValue(String::class.java),
                        child.child("mediaType").getValue(String::class.java) ?: "TEXT",
                        child.child("mimeType").getValue(String::class.java), owner)
                }
                if (auth.currentUser?.uid == owner) {
                    messageDao.mergeRemote(entities, owner)
                    entities.filter { !it.isFromMe && it.status == "SENT" }.forEach { message ->
                        database.getReference("messages").child(conversationId).child(message.id).child("status").setValue("DELIVERED")
                    }
                    _error.value = null
                }
            }
    }

    override suspend fun refreshConversations(): Resource<Unit> = safeRequest("Could not refresh conversations.") {
        scheduleOutbox(uid())
        database.getReference("user_conversations").child(uid()).orderByValue().limitToLast(100).get().await()
        _error.value = null
    }

    override suspend fun refreshMessages(conversationId: String): Resource<Unit> = safeRequest("Could not refresh messages.") {
        messageDao.retryFailed(conversationId, uid())
        scheduleOutbox(uid())
        database.getReference("messages").child(conversationId).orderByChild("sentAt").limitToLast(100).get().await()
        _error.value = null
    }

    override suspend fun createConversation(participantIds: List<String>, title: String): Resource<Conversation> =
        safeRequest("Could not open this chat. Check your connection and try again.") {
            val owner = uid()
            val participants = (participantIds + owner).distinct().sorted()
            require(participants.size == 2 && participantIds.any { it != owner })
            val pairId = directConversationId(participants)
            val id = database.getReference("direct_conversations").child(pairId).get().await().getValue(String::class.java) ?: pairId
            val profiles = participants.associateWith { participant ->
                val profile = database.getReference("users").child(participant).get().await()
                require(profile.exists()) { "Participant unavailable" }
                mapOf("displayName" to (profile.child("displayName").getValue(String::class.java) ?: "User"),
                    "avatarUrl" to profile.child("avatarUrl").getValue(String::class.java))
            }
            val ref = database.getReference("conversations").child(id)
            suspendCancellableCoroutine<Unit> { continuation ->
                ref.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(data: MutableData): Transaction.Result {
                        if (data.value != null) return Transaction.abort()
                        if (data.value == null) data.value = mapOf("participantIds" to participants.associateWith { true },
                            "participantA" to participants[0], "participantB" to participants[1],
                            "profiles" to profiles, "createdAt" to ServerValue.TIMESTAMP, "updatedAt" to ServerValue.TIMESTAMP)
                        return Transaction.success(data)
                    }
                    override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                        if (!continuation.isActive) return
                        if (error != null) continuation.resumeWithException(error.toException())
                        else if (!committed && snapshot?.child("participantIds")?.child(owner)?.getValue(Boolean::class.java) != true)
                            continuation.resumeWithException(IllegalStateException("Chat not created"))
                        else continuation.resume(Unit)
                    }
                }, false)
            }
            database.reference.updateChildren(participants.associate { "user_conversations/$it/$id" to ServerValue.TIMESTAMP }).await()
            Conversation(id, profiles.getValue(participants.first { it != owner })["displayName"] ?: title,
                participants, null, null)
        }

    override suspend fun sendMessage(conversationId: String, content: String) =
        send(conversationId, content.trim(), null, "TEXT", null)

    override suspend fun sendMediaMessage(conversationId: String, content: String?, mediaUrl: String, mediaType: String, mimeType: String) =
        send(conversationId, content.orEmpty().trim(), mediaUrl, mediaType, mimeType)

    private suspend fun send(id: String, text: String, mediaUrl: String?, type: String, mimeType: String?): Resource<ChatMessage> =
        safeRequest("Message could not be confirmed. Check the chat before trying again.") {
            require(text.length <= 4000 && (text.isNotBlank() || mediaUrl != null))
            val owner = uid()
            val conversation = database.getReference("conversations").child(id).get().await()
            require(messageDao.pending(owner).size < 100) { "Wait for pending messages to synchronize" }
            val participants = conversation.child("participantIds").children.mapNotNull { it.key }
            require(owner in participants && participants.size == 2)
            val receiver = participants.first { it != owner }
            val messageId = requireNotNull(database.getReference("messages").child(id).push().key)
            val message = MessageEntity(messageId, id, owner, text, System.currentTimeMillis(), true, "SENDING",
                mediaUrl, type, mimeType, owner, receiver)
            messageDao.insert(message)
            scheduleOutbox(owner)
            syncScope.launch { flushOutbox(owner, false) }
            message.toDomain()
        }

    private fun scheduleOutbox(owner: String) {
        val request = androidx.work.OneTimeWorkRequestBuilder<OutboxWorker>()
            .setInputData(androidx.work.workDataOf("owner" to owner))
            .setConstraints(androidx.work.Constraints.Builder().setRequiredNetworkType(androidx.work.NetworkType.CONNECTED).build())
            .setBackoffCriteria(androidx.work.BackoffPolicy.EXPONENTIAL, 10, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        androidx.work.WorkManager.getInstance(context).enqueueUniqueWork("outbox-$owner", androidx.work.ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    suspend fun flushOutbox(owner: String, finalAttempt: Boolean): Boolean {
        syncMutex.lock()
        try {
            if (auth.currentUser?.uid != owner) return true
            for (message in messageDao.pending(owner)) {
                if (auth.currentUser?.uid != owner) return true
                try {
                    kotlinx.coroutines.withTimeout(20_000) { synchronizeMessage(message) }
                } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                    return false
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!finalAttempt && e !is IllegalArgumentException) return false
                    messageDao.updateStatus(message.id, owner, "FAILED")
                    _error.value = "Some messages failed. Tap retry to send them again."
                }
            }
            return messageDao.pending(owner).isEmpty()
        } finally {
            syncMutex.unlock()
        }
    }

    private suspend fun synchronizeMessage(message: MessageEntity) {
        val owner = message.ownerId
        val id = message.conversationId
        val messageId = message.id
        require(database.getReference("users").child(message.receiverId).get().await().exists())
        val ref = database.getReference("messages").child(id).child(messageId)
        if (!ref.get().await().exists()) {
            val payload = mapOf(
                "senderId" to owner, "content" to message.content, "sentAt" to ServerValue.TIMESTAMP,
                "status" to "SENT", "mediaUrl" to message.mediaUrl,
                "mediaType" to message.mediaType, "mimeType" to message.mimeType
            )
            database.reference.updateChildren(mapOf(
                "messages/$id/$messageId" to payload,
                "conversations/$id/lastMessage" to message.content.ifBlank { "Photo" },
                "conversations/$id/updatedAt" to ServerValue.TIMESTAMP,
                "user_conversations/$owner/$id" to ServerValue.TIMESTAMP,
                "user_conversations/${message.receiverId}/$id" to ServerValue.TIMESTAMP,
                "conversations/$id/unread/${message.receiverId}/$messageId" to true
            )).await()
        }
        val confirmed = ref.get().await()
        if (auth.currentUser?.uid == owner) {
            messageDao.updateStatus(messageId, owner, confirmed.child("status").getValue(String::class.java) ?: "SENT")
        }
    }

    override suspend fun markAsRead(conversationId: String, messageIds: List<String>): Resource<Unit> =
        safeRequest("Unable to update read status.") {
            val owner = uid()
            if (messageIds.isNotEmpty()) {
                val updates = mutableMapOf<String, Any?>()
                messageIds.distinct().take(100).forEach { id ->
                    updates["messages/$conversationId/$id/status"] = "READ"
                    updates["conversations/$conversationId/unread/$owner/$id"] = null
                }
                database.reference.updateChildren(updates).await()
            }
        }

    companion object {
        fun directConversationId(participants: List<String>): String =
            MessageDigest.getInstance("SHA-256").digest(participants.sorted().joinToString("\u0000").toByteArray())
                .joinToString("") { "%02x".format(it) }
    }
}
