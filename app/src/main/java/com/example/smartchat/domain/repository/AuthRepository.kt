package com.example.smartchat.domain.repository

import com.example.smartchat.domain.model.User
import com.example.smartchat.util.Resource
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<User?>
    val userId: Flow<String?>
    val isLoggedIn: Flow<Boolean>

    suspend fun register(
        email: String,
        password: String,
        displayName: String,
        idToken: String? = null
    ): Resource<User>

    suspend fun login(
        email: String,
        password: String,
        idToken: String? = null
    ): Resource<User>

    suspend fun logout()
    suspend fun getAccessToken(): String?
}
