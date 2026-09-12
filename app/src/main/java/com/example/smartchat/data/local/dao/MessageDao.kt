package com.example.smartchat.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.smartchat.data.local.entity.MessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE ownerId = :ownerId AND id IN (:ids)")
    suspend fun findMessages(ownerId: String, ids: List<String>): List<MessageEntity>

    @androidx.room.Transaction
    suspend fun mergeRemote(messages: List<MessageEntity>, ownerId: String) {
        val existing = findMessages(ownerId, messages.map { it.id }).associateBy { it.id }
        insertAll(messages.map { remote ->
            val local = existing[remote.id]
            val status = when {
                local?.status == "READ" -> "READ"
                local?.status == "DELIVERED" && remote.status != "READ" -> "DELIVERED"
                local?.status == "SENDING" && remote.status == "SENT" -> "SENDING"
                else -> remote.status
            }
            remote.copy(status = status, receiverId = local?.receiverId.orEmpty())
        })
    }
    @Query("SELECT * FROM messages WHERE ownerId = :ownerId AND status = 'SENDING' ORDER BY sentAt, id LIMIT 100")
    suspend fun pending(ownerId: String): List<MessageEntity>

    @Query("UPDATE messages SET status = :status WHERE id = :id AND ownerId = :ownerId AND status = 'SENDING'")
    suspend fun updateStatus(id: String, ownerId: String, status: String)

    @Query("UPDATE messages SET status = 'SENDING' WHERE conversationId = :conversationId AND ownerId = :ownerId AND status = 'FAILED'")
    suspend fun retryFailed(conversationId: String, ownerId: String)
    @Query("SELECT * FROM (SELECT * FROM messages WHERE conversationId = :conversationId AND ownerId = :ownerId AND (:beforeTimestamp IS NULL OR sentAt < :beforeTimestamp OR (sentAt = :beforeTimestamp AND id < :beforeId)) ORDER BY sentAt DESC, id DESC LIMIT :limit) ORDER BY sentAt ASC, id ASC")
    fun observeByConversation(conversationId: String, ownerId: String, limit: Int = 100, beforeTimestamp: Long? = null, beforeId: String? = null): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<MessageEntity>)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteByConversation(conversationId: String)

    @Query("DELETE FROM messages")
    suspend fun clearAll()
}
