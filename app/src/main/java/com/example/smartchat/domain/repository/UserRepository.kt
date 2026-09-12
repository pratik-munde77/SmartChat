package com.example.smartchat.domain.repository

import com.example.smartchat.domain.model.User
import com.example.smartchat.util.Resource
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    fun getAllUsers(): Flow<Resource<List<User>>>
    suspend fun getUserById(userId: String): Resource<User>
    fun searchUsers(query: String): Flow<Resource<List<User>>>
    suspend fun updateUserProfile(userId: String, displayName: String?, avatarUrl: String?, status: String? = null): Resource<Unit>
}
