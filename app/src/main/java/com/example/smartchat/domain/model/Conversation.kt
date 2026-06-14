package com.example.smartchat.domain.model

data class Conversation(
    val id: String,
    val title: String,
    val participantIds: List<String>,
    val lastMessagePreview: String?,
    val lastMessageAt: Long?,
    val unreadCount: Int = 0,
    val avatarUrl: String? = null
)
