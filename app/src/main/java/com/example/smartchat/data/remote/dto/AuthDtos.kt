package com.example.smartchat.data.remote.dto

data class LoginRequest(
    val email: String,
    val password: String,
    val idToken: String? = null
)

data class RegisterRequest(
    val email: String,
    val password: String,
    val displayName: String,
    val idToken: String? = null
)

data class AuthResponse(
    val accessToken: String,
    val user: UserDto
)

data class UserDto(
    val id: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val status: String? = null
)
