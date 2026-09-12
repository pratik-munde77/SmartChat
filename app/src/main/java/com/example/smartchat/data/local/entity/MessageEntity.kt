package com.example.smartchat.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    indices = [Index("conversationId"), Index("sentAt")]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val content: String,
    val sentAt: Long,
    val isFromMe: Boolean,
    val status: String = "SENT",
    val mediaUrl: String? = null,
    val mediaType: String = "TEXT",
    val mimeType: String? = null,
    @androidx.room.ColumnInfo(defaultValue = "''") val ownerId: String = "",
    @androidx.room.ColumnInfo(defaultValue = "''") val receiverId: String = ""
)
