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
            .addMigrations(object : androidx.room.migration.Migration(3, 4) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE messages ADD COLUMN receiverId TEXT NOT NULL DEFAULT ''")
                }
            }, object : androidx.room.migration.Migration(2, 3) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE conversations ADD COLUMN ownerId TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE messages ADD COLUMN ownerId TEXT NOT NULL DEFAULT ''")
                }
            }, object : androidx.room.migration.Migration(1, 2) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE messages ADD COLUMN mediaUrl TEXT")
                    db.execSQL("ALTER TABLE messages ADD COLUMN mediaType TEXT NOT NULL DEFAULT 'TEXT'")
                    db.execSQL("ALTER TABLE messages ADD COLUMN mimeType TEXT")
                }
            })
            .build()

    @Provides
    fun provideConversationDao(database: SmartChatDatabase): ConversationDao =
        database.conversationDao()

    @Provides
    fun provideMessageDao(database: SmartChatDatabase): MessageDao =
        database.messageDao()
}
