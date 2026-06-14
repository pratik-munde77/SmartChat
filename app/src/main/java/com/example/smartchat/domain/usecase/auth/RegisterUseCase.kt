package com.example.smartchat.domain.usecase.auth

import com.example.smartchat.domain.model.User
import com.example.smartchat.domain.repository.AuthRepository
import com.example.smartchat.util.Resource
import javax.inject.Inject

class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        username: String,
        password: String,
        displayName: String
    ): Resource<User> {
        if (username.isBlank() || password.isBlank() || displayName.isBlank()) {
            return Resource.Error("All fields are required")
        }
        if (password.length < 6) {
            return Resource.Error("Password must be at least 6 characters")
        }
        return authRepository.register(username.trim(), password, displayName.trim())
    }
}
