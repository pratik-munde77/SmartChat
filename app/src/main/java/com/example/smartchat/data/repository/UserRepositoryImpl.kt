package com.example.smartchat.data.repository

import com.example.smartchat.domain.model.User
import com.example.smartchat.domain.repository.UserRepository
import com.example.smartchat.util.Resource
import com.example.smartchat.util.safeRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.database.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val auth: FirebaseAuth
) : UserRepository {
    private fun DataSnapshot.toUser(): User? {
        if (!exists()) return null
        val id = key ?: return null
        return User(id, if (id == auth.currentUser?.uid) auth.currentUser?.email.orEmpty() else "",
            child("displayName").getValue(String::class.java) ?: "User",
            child("avatarUrl").getValue(String::class.java), child("status").getValue(String::class.java))
    }

    private fun observe(query: Query): Flow<Resource<List<User>>> = callbackFlow {
        trySend(Resource.Loading)
        val timeout = launch {
            delay(15_000)
            trySend(Resource.Error("The user directory is not responding. Check your connection, then tap Retry."))
        }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                timeout.cancel()
                trySend(Resource.Success(snapshot.children.mapNotNull { it.toUser() }.filter { it.id != auth.currentUser?.uid }))
            }
            override fun onCancelled(error: DatabaseError) {
                timeout.cancel()
                trySend(Resource.Error(if (error.code == DatabaseError.PERMISSION_DENIED)
                    "Your account cannot access the user directory. Contact the app administrator to check database permissions."
                    else "Unable to load users. Check your connection and tap Retry."))
            }
        }
        query.addValueEventListener(listener)
        awaitClose { timeout.cancel(); query.removeEventListener(listener) }
    }

    override fun getAllUsers() = observe(database.getReference("users").orderByChild("searchName").limitToFirst(100))
    override fun searchUsers(query: String): Flow<Resource<List<User>>> {
        val normalized = query.trim().lowercase(Locale.ROOT).take(100)
        return observe(database.getReference("users").orderByChild("searchName")
            .startAt(normalized).endAt(normalized + "\uf8ff").limitToFirst(100))
    }
    override suspend fun getUserById(userId: String): Resource<User> = safeRequest("User is unavailable.") {
        requireNotNull(database.getReference("users").child(userId).get().await().toUser())
    }
    override suspend fun updateUserProfile(userId: String, displayName: String?, avatarUrl: String?, status: String?): Resource<Unit> =
        safeRequest("Could not update your profile. Please try again.") {
            val user = requireNotNull(auth.currentUser)
            require(user.uid == userId)
            val updates = mutableMapOf<String, Any?>()
            displayName?.let {
                require(it.trim().length in 1..100)
                updates["displayName"] = it.trim()
                updates["searchName"] = it.trim().lowercase(Locale.ROOT)
            }
            avatarUrl?.let { require(it.startsWith("https://")); updates["avatarUrl"] = it }
            status?.let { require(it.length <= 200); updates["status"] = it.trim() }
            database.getReference("users").child(userId).updateChildren(updates).await()
            user.updateProfile(userProfileChangeRequest {
                displayName?.let { this.displayName = it.trim() }
                avatarUrl?.let { photoUri = android.net.Uri.parse(it) }
            }).await()
        }
}
