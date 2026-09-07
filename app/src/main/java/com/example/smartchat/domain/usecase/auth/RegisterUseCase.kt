package com.example.smartchat.domain.usecase.auth

import com.example.smartchat.domain.model.User
import com.example.smartchat.domain.repository.AuthRepository
import com.example.smartchat.util.Resource
import javax.inject.Inject

class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        email: String,
        password: String,
        displayName: String,
        idToken: String? = null
    ): Resource<User> {
        if (idToken.isNullOrBlank() && (email.isBlank() || password.isBlank())) {
            return Resource.Error("Email and password are required")
        }
        if (displayName.isBlank()) {
            return Resource.Error("Display name is required")
        }
        return authRepository.register(
            email = email.trim(),
            password = password,
            displayName = displayName.trim(),
            idToken = idToken
        )
    }
}
