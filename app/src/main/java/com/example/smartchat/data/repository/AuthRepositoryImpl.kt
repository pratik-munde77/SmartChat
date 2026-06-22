package com.example.smartchat.data.repository

import com.example.smartchat.data.local.TokenDataStore
import com.example.smartchat.domain.model.User
import com.example.smartchat.domain.repository.AuthRepository
import com.example.smartchat.util.Resource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val tokenDataStore: TokenDataStore,
    private val firebaseAuth: FirebaseAuth
) : AuthRepository {

    override val isLoggedIn: Flow<Boolean> = tokenDataStore.isLoggedIn

    override val currentUser: Flow<User?> = combine(
        tokenDataStore.userId,
        tokenDataStore.email,
        tokenDataStore.displayName
    ) { userId, email, displayName ->
        if (userId.isNullOrBlank()) null
        else User(
            id = userId,
            email = email.orEmpty(),
            displayName = displayName.orEmpty()
        )
    }

    override suspend fun register(
        email: String,
        password: String,
        displayName: String,
        idToken: String?
    ): Resource<User> = runCatching {
        val user = if (idToken != null) {
            firebaseAuth.currentUser ?: throw Exception("Google sign-in failed")
        } else {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user ?: throw Exception("User creation failed")
            
            val profileUpdates = userProfileChangeRequest {
                this.displayName = displayName
            }
            firebaseUser.updateProfile(profileUpdates).await()
            firebaseUser
        }

        val token = user.getIdToken(false).await().token ?: "firebase_session"

        tokenDataStore.saveSession(
            token = token,
            userId = user.uid,
            email = user.email ?: email,
            displayName = user.displayName ?: displayName
        )
        User(user.uid, user.email ?: email, user.displayName ?: displayName)
    }.fold(
        onSuccess = { Resource.Success(it) },
        onFailure = { Resource.Error(it.message ?: "Registration failed", it) }
    )

    override suspend fun login(
        email: String,
        password: String,
        idToken: String?
    ): Resource<User> = runCatching {
        val user = if (idToken != null) {
            firebaseAuth.currentUser ?: throw Exception("Google login failed")
        } else {
            val authResult = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            authResult.user ?: throw Exception("Login failed")
        }

        val token = user.getIdToken(false).await().token ?: "firebase_session"

        tokenDataStore.saveSession(
            token = token,
            userId = user.uid,
            email = user.email.orEmpty(),
            displayName = user.displayName ?: "User"
        )
        User(user.uid, user.email.orEmpty(), user.displayName ?: "User")
    }.fold(
        onSuccess = { Resource.Success(it) },
        onFailure = { Resource.Error(it.message ?: "Login failed", it) }
    )

    override suspend fun logout() {
        firebaseAuth.signOut()
        tokenDataStore.clear()
    }

    override suspend fun getAccessToken(): String? = tokenDataStore.getAccessToken()
}
