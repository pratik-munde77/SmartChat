package com.example.smartchat.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val participantIds: String,
    val lastMessagePreview: String?,
    val lastMessageAt: Long?,
    val unreadCount: Int = 0,
    val avatarUrl: String? = null,
    @androidx.room.ColumnInfo(defaultValue = "''") val ownerId: String = ""
)
