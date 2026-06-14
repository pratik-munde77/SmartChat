package com.example.smartchat.data.repository

import com.example.smartchat.data.local.TokenDataStore
import com.example.smartchat.data.mapper.toDomain
import com.example.smartchat.data.remote.api.AuthApi
import com.example.smartchat.data.remote.dto.LoginRequest
import com.example.smartchat.data.remote.dto.RegisterRequest
import com.example.smartchat.domain.model.User
import com.example.smartchat.domain.repository.AuthRepository
import com.example.smartchat.util.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val tokenDataStore: TokenDataStore
) : AuthRepository {

    override val isLoggedIn: Flow<Boolean> = tokenDataStore.isLoggedIn

    override val currentUser: Flow<User?> = combine(
        tokenDataStore.userId,
        tokenDataStore.displayName
    ) { userId, displayName ->
        if (userId.isNullOrBlank()) null
        else User(
            id = userId,
            username = userId,
            displayName = displayName.orEmpty()
        )
    }

    override suspend fun register(
        username: String,
        password: String,
        displayName: String
    ): Resource<User> = runCatching {
        val response = authApi.register(RegisterRequest(username, password, displayName))
        tokenDataStore.saveSession(response.accessToken, response.user.id, response.user.displayName)
        response.user.toDomain()
    }.fold(
        onSuccess = { Resource.Success(it) },
        onFailure = { Resource.Error(it.message ?: "Registration failed", it) }
    )

    override suspend fun login(username: String, password: String): Resource<User> = runCatching {
        val response = authApi.login(LoginRequest(username, password))
        tokenDataStore.saveSession(response.accessToken, response.user.id, response.user.displayName)
        response.user.toDomain()
    }.fold(
        onSuccess = { Resource.Success(it) },
        onFailure = { Resource.Error(it.message ?: "Login failed", it) }
    )

    override suspend fun logout() {
        tokenDataStore.clear()
    }

    override suspend fun getAccessToken(): String? = tokenDataStore.getAccessToken()
}
