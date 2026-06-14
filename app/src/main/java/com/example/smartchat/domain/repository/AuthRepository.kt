package com.example.smartchat.domain.repository

import com.example.smartchat.domain.model.User
import com.example.smartchat.util.Resource
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<User?>
    val isLoggedIn: Flow<Boolean>

    suspend fun register(username: String, password: String, displayName: String): Resource<User>
    suspend fun login(username: String, password: String): Resource<User>
    suspend fun logout()
    suspend fun getAccessToken(): String?
}
