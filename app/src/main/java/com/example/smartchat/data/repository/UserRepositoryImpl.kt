package com.example.smartchat.data.repository

import com.example.smartchat.domain.model.User
import com.example.smartchat.domain.repository.UserRepository
import com.example.smartchat.util.Resource
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase
) : UserRepository {

    override fun getAllUsers(): Flow<Resource<List<User>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val users = snapshot.children.mapNotNull { child ->
                    val id = child.child("id").getValue(String::class.java) ?: return@mapNotNull null
                    val email = child.child("email").getValue(String::class.java) ?: ""
                    val displayName = child.child("displayName").getValue(String::class.java) ?: ""
                    val avatarUrl = child.child("avatarUrl").getValue(String::class.java)
                    User(id, email, displayName, avatarUrl)
                }
                trySend(Resource.Success(users))
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(Resource.Error(error.message))
            }
        }
        val ref = database.getReference("users")
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    override suspend fun getUserById(userId: String): Resource<User> = runCatching {
        val snapshot = database.getReference("users").child(userId).get().await()
        val id = snapshot.child("id").getValue(String::class.java) ?: throw Exception("User not found")
        val email = snapshot.child("email").getValue(String::class.java) ?: ""
        val displayName = snapshot.child("displayName").getValue(String::class.java) ?: ""
        val avatarUrl = snapshot.child("avatarUrl").getValue(String::class.java)
        User(id, email, displayName, avatarUrl)
    }.fold(
        onSuccess = { Resource.Success(it) },
        onFailure = { Resource.Error(it.message ?: "Failed to get user") }
    )

    override fun searchUsers(query: String): Flow<Resource<List<User>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val users = snapshot.children.mapNotNull { child ->
                    val id = child.child("id").getValue(String::class.java) ?: return@mapNotNull null
                    val email = child.child("email").getValue(String::class.java) ?: ""
                    val displayName = child.child("displayName").getValue(String::class.java) ?: ""
                    val avatarUrl = child.child("avatarUrl").getValue(String::class.java)
                    
                    if (displayName.contains(query, ignoreCase = true) || 
                        email.contains(query, ignoreCase = true)) {
                        User(id, email, displayName, avatarUrl)
                    } else null
                }
                trySend(Resource.Success(users))
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(Resource.Error(error.message))
            }
        }
        val ref = database.getReference("users")
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    override suspend fun updateUserProfile(
        userId: String,
        displayName: String?,
        avatarUrl: String?
    ): Resource<Unit> = runCatching {
        val updates = mutableMapOf<String, Any>()
        displayName?.let { updates["displayName"] = it }
        avatarUrl?.let { updates["avatarUrl"] = it }
        
        if (updates.isNotEmpty()) {
            database.getReference("users").child(userId).updateChildren(updates).await()
        }
        Unit
    }.fold(
        onSuccess = { Resource.Success(it) },
        onFailure = { Resource.Error(it.message ?: "Update failed") }
    )
}
