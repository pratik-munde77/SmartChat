package com.example.smartchat.domain.model

data class User(
    val id: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val status: String? = null,
    val online: Boolean = false,
    val lastActive: Long? = null
)
