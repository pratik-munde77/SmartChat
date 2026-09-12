package com.example.smartchat.data.repository

import com.example.smartchat.domain.repository.NotificationRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth, private val database: FirebaseDatabase
) : NotificationRepository {
    override suspend fun registerDeviceToken() {
        try { registerRefreshedToken(FirebaseMessaging.getInstance().token.await()) }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { /* FCM retries token delivery; registration also runs on next foreground. */ }
    }
    override suspend fun registerRefreshedToken(token: String) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val key = MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString("") { "%02x".format(it) }
            database.getReference("deviceTokens").child(uid).child(key).setValue(token).await()
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { /* Retry on next foreground. */ }
    }
}
