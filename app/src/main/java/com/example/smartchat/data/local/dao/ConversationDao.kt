package com.example.smartchat.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.smartchat.data.local.entity.ConversationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("DELETE FROM conversations WHERE ownerId = :ownerId")
    suspend fun clearOwner(ownerId: String)

    @androidx.room.Transaction
    suspend fun replaceOwner(ownerId: String, conversations: List<ConversationEntity>) {
        clearOwner(ownerId)
        insertAll(conversations)
    }
    @Query("SELECT * FROM conversations WHERE ownerId = :ownerId ORDER BY lastMessageAt DESC, id DESC")
    fun observeAll(ownerId: String): Flow<List<ConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(conversations: List<ConversationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(conversation: ConversationEntity)

    @Query("UPDATE conversations SET unreadCount = 0 WHERE id = :conversationId")
    suspend fun clearUnread(conversationId: String)

    @Query("DELETE FROM conversations")
    suspend fun clearAll()
}
