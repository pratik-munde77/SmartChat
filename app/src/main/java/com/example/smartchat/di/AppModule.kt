package com.example.smartchat.di

import com.example.smartchat.data.repository.AiRepositoryImpl
import com.example.smartchat.data.repository.AuthRepositoryImpl
import com.example.smartchat.data.repository.ChatRepositoryImpl
import com.example.smartchat.data.repository.MediaRepositoryImpl
import com.example.smartchat.data.repository.NotificationRepositoryImpl
import com.example.smartchat.data.repository.UserRepositoryImpl
import com.example.smartchat.domain.repository.AiRepository
import com.example.smartchat.domain.repository.AuthRepository
import com.example.smartchat.domain.repository.ChatRepository
import com.example.smartchat.domain.repository.MediaRepository
import com.example.smartchat.domain.repository.NotificationRepository
import com.example.smartchat.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository

    @Binds
    @Singleton
    abstract fun bindAiRepository(impl: AiRepositoryImpl): AiRepository

    @Binds
    @Singleton
    abstract fun bindMediaRepository(impl: MediaRepositoryImpl): MediaRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(impl: NotificationRepositoryImpl): NotificationRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository
}
