package com.example.smartchat.domain.usecase.auth

import com.example.smartchat.domain.model.User
import com.example.smartchat.domain.repository.AuthRepository
import com.example.smartchat.util.Resource
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        email: String,
        password: String,
        idToken: String? = null
    ): Resource<User> {
        if (idToken.isNullOrBlank() && (email.isBlank() || password.isBlank())) {
            return Resource.Error("Email and password are required")
        }
        if (idToken.isNullOrBlank() && !email.trim().matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            return Resource.Error("Enter a valid email address")
        }
        return authRepository.login(email.trim(), password, idToken)
    }
}
