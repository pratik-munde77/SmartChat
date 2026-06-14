package com.example.smartchat.domain.repository

interface NotificationRepository {
    suspend fun registerDeviceToken()
    suspend fun registerRefreshedToken(token: String)
}
