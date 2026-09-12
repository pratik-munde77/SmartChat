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
        if (idToken.isNullOrBlank() && (password.length < 8 || !email.trim().matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")))) {
            return Resource.Error("Use a valid email and a password of at least 8 characters")
        }
        if (idToken.isNullOrBlank() && displayName.isBlank()) {
            return Resource.Error("Display name is required")
        }
        if (displayName.trim().length > 100) return Resource.Error("Name must be 100 characters or fewer")
        return authRepository.register(
            email = email.trim(),
            password = password,
            displayName = displayName.trim(),
            idToken = idToken
        )
    }
}
