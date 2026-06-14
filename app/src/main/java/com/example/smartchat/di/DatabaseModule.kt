package com.example.smartchat.di

import android.content.Context
import androidx.room.Room
import com.example.smartchat.data.local.SmartChatDatabase
import com.example.smartchat.data.local.dao.ConversationDao
import com.example.smartchat.data.local.dao.MessageDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SmartChatDatabase =
        Room.databaseBuilder(context, SmartChatDatabase::class.java, "smart_chat.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideConversationDao(database: SmartChatDatabase): ConversationDao =
        database.conversationDao()

    @Provides
    fun provideMessageDao(database: SmartChatDatabase): MessageDao =
        database.messageDao()
}
