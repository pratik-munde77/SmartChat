package com.example.smartchat.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.smartchat.data.local.dao.ConversationDao
import com.example.smartchat.data.local.dao.MessageDao
import com.example.smartchat.data.local.entity.ConversationEntity
import com.example.smartchat.data.local.entity.MessageEntity

@Database(
    entities = [ConversationEntity::class, MessageEntity::class],
    version = 2,
    exportSchema = false
)
abstract class SmartChatDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
}
