package com.example.smartchat.data.remote.dto

data class ConversationDto(
    val id: String,
    val title: String,
    val participantIds: List<String>,
    val lastMessagePreview: String?,
    val lastMessageAt: Long?,
    val unreadCount: Int = 0,
    val avatarUrl: String? = null
)

data class MessageDto(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val content: String,
    val sentAt: Long,
    val status: String = "SENT",
    val mediaUrl: String? = null,
    val mediaType: String? = "TEXT",
    val mimeType: String? = null
)

data class SendMessageRequest(
    val content: String? = null,
    val mediaUrl: String? = null,
    val mediaType: String? = null,
    val mimeType: String? = null
)

data class CreateConversationRequest(
    val participantIds: List<String>,
    val title: String
)

data class SmartReplyRequest(
    val conversationId: String,
    val lastMessages: List<String>
)

data class SmartReplyDto(
    val text: String,
    val confidence: Float = 1f
)

data class RegisterDeviceTokenRequest(
    val token: String,
    val platform: String = "ANDROID"
)
