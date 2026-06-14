package com.example.smartchat.data.repository

import android.util.Log
import com.example.smartchat.data.remote.api.NotificationApi
import com.example.smartchat.data.remote.dto.RegisterDeviceTokenRequest
import com.example.smartchat.domain.repository.NotificationRepository
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val notificationApi: NotificationApi
) : NotificationRepository {

    override suspend fun registerDeviceToken() {
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            registerRefreshedToken(token)
        }.onFailure {
            Log.w(TAG, "Failed to register FCM token", it)
        }
    }

    override suspend fun registerRefreshedToken(token: String) {
        runCatching {
            notificationApi.registerDeviceToken(
                RegisterDeviceTokenRequest(token = token, platform = "ANDROID")
            )
        }.onFailure {
            Log.w(TAG, "Failed to register refreshed FCM token", it)
        }
    }

    companion object {
        private const val TAG = "NotificationRepository"
    }
}
