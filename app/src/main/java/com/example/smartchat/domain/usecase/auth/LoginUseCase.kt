package com.example.smartchat.domain.usecase.auth

import com.example.smartchat.domain.model.User
import com.example.smartchat.domain.repository.AuthRepository
import com.example.smartchat.util.Resource
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(username: String, password: String): Resource<User> {
        if (username.isBlank() || password.isBlank()) {
            return Resource.Error("Username and password are required")
        }
        return authRepository.login(username.trim(), password)
    }
}
