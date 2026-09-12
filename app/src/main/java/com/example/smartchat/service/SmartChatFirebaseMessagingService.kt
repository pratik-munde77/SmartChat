package com.example.smartchat.service

import com.example.smartchat.data.local.TokenDataStore
import com.example.smartchat.data.repository.PresenceManager
import com.example.smartchat.domain.repository.NotificationRepository
import com.example.smartchat.util.NotificationHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@AndroidEntryPoint
class SmartChatFirebaseMessagingService : FirebaseMessagingService() {
    @Inject lateinit var notificationRepository: NotificationRepository
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var auth: FirebaseAuth
    @Inject lateinit var preferences: TokenDataStore
    @Inject lateinit var presence: PresenceManager
    @Inject lateinit var database: com.google.firebase.database.FirebaseDatabase
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    override fun onNewToken(token: String) { scope.launch { notificationRepository.registerRefreshedToken(token) } }
    override fun onMessageReceived(message: RemoteMessage) {
        val uid = auth.currentUser?.uid ?: return
        if (message.data["recipientId"] != uid || message.data["senderId"] == uid) return
        val cid = message.data["conversationId"]?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{1,128}")) } ?: return
        val mid = message.data["messageId"]?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{1,128}")) } ?: return
        database.getReference("messages").child(cid).child(mid).child("status").setValue("DELIVERED")
        runBlocking {
            if (!preferences.notificationsEnabled.first() || presence.activeConversation == cid) return@runBlocking
            val seen = getSharedPreferences("notification_dedupe", MODE_PRIVATE)
            val key = "$uid:$mid"
            synchronized(seen) {
                if (seen.contains(key)) return@synchronized
                val editor = seen.edit()
                if (seen.all.size > 500) {
                    seen.all.entries.sortedBy { it.value as? Long ?: 0L }.take(100).forEach { editor.remove(it.key) }
                }
                notificationHelper.showMessageNotification(cid, message.data["title"] ?: "New message",
                    message.data["body"] ?: "New message", message.data["mediaType"] ?: "TEXT")
                editor.putLong(key, System.currentTimeMillis()).apply()
            }
        }
    }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
