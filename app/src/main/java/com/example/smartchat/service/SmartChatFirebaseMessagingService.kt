package com.example.smartchat.service

import android.util.Log
import com.example.smartchat.domain.repository.NotificationRepository
import com.example.smartchat.util.NotificationHelper
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SmartChatFirebaseMessagingService : FirebaseMessagingService() {

    @Inject lateinit var notificationRepository: NotificationRepository
    @Inject lateinit var notificationHelper: NotificationHelper

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        scope.launch {
            notificationRepository.registerRefreshedToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val conversationId = message.data["conversationId"] ?: return
        val title = message.notification?.title ?: "Smart Chat"
        val body = message.notification?.body ?: "New message"
        val mediaType = message.data["mediaType"] ?: "TEXT"

        notificationHelper.showMessageNotification(
            conversationId = conversationId,
            title = title,
            body = body,
            mediaType = mediaType
        )
    }

    companion object {
        private const val TAG = "SmartChatFCM"
    }
}
