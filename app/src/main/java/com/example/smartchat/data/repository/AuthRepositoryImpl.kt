package com.example.smartchat.data.repository

import androidx.room.withTransaction
import com.example.smartchat.data.local.TokenDataStore
import com.example.smartchat.data.local.SmartChatDatabase
import com.example.smartchat.domain.model.User
import com.example.smartchat.domain.repository.AuthRepository
import com.example.smartchat.util.Resource
import com.example.smartchat.util.authRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val tokenDataStore: TokenDataStore,
    private val firebaseAuth: FirebaseAuth,
    private val database: FirebaseDatabase,
    private val cache: SmartChatDatabase,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    private val presence: PresenceManager
) : AuthRepository {
    private val authenticating = MutableStateFlow(false)
    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val firebaseUser: Flow<User?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser?.let { User(it.uid, it.email.orEmpty(), it.displayName.orEmpty(), it.photoUrl?.toString()) })
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()
    @OptIn(ExperimentalCoroutinesApi::class)
    override val currentUser: Flow<User?> = combine(firebaseUser, authenticating) { user, busy ->
        user?.takeUnless { busy }?.let {
            val current = firebaseAuth.currentUser
            it.copy(displayName = current?.displayName.orEmpty(), avatarUrl = current?.photoUrl?.toString())
        }
    }.distinctUntilChanged().transformLatest { user ->
        // Authentication is authoritative; database availability must not gate a valid session.
        emit(user)
        if (user != null) {
            while (currentCoroutineContext().isActive) {
                val current = firebaseAuth.currentUser?.takeIf { it.uid == user.id } ?: break
                try {
                    tokenDataStore.saveSession(user.id)
                    withTimeout(15_000) { ensureProfile(current) }
                    break
                } catch (_: TimeoutCancellationException) {
                    // Retry profile provisioning independently of sign-in, including after restart.
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Profile/chat screens report database errors; never label these as bad credentials.
                }
                delay(60_000)
            }
        }
    }.shareIn(sessionScope, SharingStarted.WhileSubscribed(5_000), replay = 1)
    override val userId = currentUser.map { it?.id }.distinctUntilChanged()
    override val isLoggedIn = userId.map { it != null }.distinctUntilChanged()

    override suspend fun register(email: String, password: String, displayName: String, idToken: String?): Resource<User> =
        authenticate {
            val user = if (idToken != null) {
                firebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await().user
            } else {
                firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await().user?.also {
                    it.updateProfile(userProfileChangeRequest { this.displayName = displayName.trim() }).await()
                }
            } ?: error("Authentication failed")
            User(user.uid, user.email.orEmpty(), user.displayName.orEmpty(), user.photoUrl?.toString())
        }

    override suspend fun login(email: String, password: String, idToken: String?): Resource<User> =
        authenticate {
            val user = if (idToken != null) {
                firebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await().user
            } else {
                firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await().user
            } ?: error("Authentication failed")
            User(user.uid, user.email.orEmpty(), user.displayName.orEmpty(), user.photoUrl?.toString())
        }

    private suspend fun authenticate(block: suspend () -> User): Resource<User> {
        if (!authenticating.compareAndSet(false, true)) return Resource.Error("Sign-in is already in progress.")
        return try {
            authRequest(block)
        } finally {
            authenticating.value = false
        }
    }

    private suspend fun ensureProfile(user: com.google.firebase.auth.FirebaseUser): User {
        val ref = database.getReference("users").child(user.uid)
        val existing = ref.get().await()
        val name = existing.child("displayName").getValue(String::class.java)?.trim()?.takeIf { it.isNotEmpty() }
            ?: user.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "User"
        val updates = mutableMapOf<String, Any?>()
        if (!existing.hasChild("id")) updates["id"] = user.uid
        if (existing.child("displayName").getValue(String::class.java).isNullOrBlank()) updates["displayName"] = name.take(100)
        if (existing.child("searchName").getValue(String::class.java).isNullOrBlank())
            updates["searchName"] = name.take(100).lowercase(java.util.Locale.ROOT)
        if (!existing.hasChild("createdAt")) updates["createdAt"] = ServerValue.TIMESTAMP
        if (!existing.exists()) {
            updates["avatarUrl"] = user.photoUrl?.toString()
            updates["status"] = ""
        }
        if (existing.hasChild("email")) updates["email"] = null
        if (updates.isNotEmpty()) ref.updateChildren(updates).await()
        return User(user.uid, user.email.orEmpty(), existing.child("displayName").getValue(String::class.java)
            ?: user.displayName.orEmpty())
    }

    override suspend fun logout() = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
        val owner = firebaseAuth.currentUser?.uid
        presence.disconnectSession()
        if (owner != null) {
            try {
                kotlinx.coroutines.withTimeoutOrNull(2_000) {
                    val token = com.google.firebase.messaging.FirebaseMessaging.getInstance().token.await()
                    val key = java.security.MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString("") { "%02x".format(it) }
                    database.getReference("deviceTokens").child(owner).child(key).removeValue().await()
                }
            } catch (_: Exception) { /* Offline logout still clears the local session; incoming pushes also check recipient identity. */ }
            androidx.work.WorkManager.getInstance(context).cancelUniqueWork("outbox-$owner")
        }
        firebaseAuth.signOut()
        context.getSystemService(android.app.NotificationManager::class.java).cancelAll()
        database.purgeOutstandingWrites()
        cache.withTransaction {
            cache.messageDao().clearAll()
            cache.conversationDao().clearAll()
        }
        tokenDataStore.clear()
    }

    override suspend fun getAccessToken(): String? = firebaseAuth.currentUser?.getIdToken(false)?.await()?.token
}
