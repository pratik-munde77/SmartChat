package com.example.smartchat.domain.model

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val content: String,
    val sentAt: Long,
    val isFromMe: Boolean,
    val status: MessageStatus = MessageStatus.SENT,
    val mediaUrl: String? = null,
    val mediaType: MessageType = MessageType.TEXT,
    val mimeType: String? = null
) {
    val displayText: String
        get() = when {
            content.isNotBlank() -> content
            mediaType == MessageType.IMAGE -> "Photo"
            mediaType == MessageType.VIDEO -> "Video"
            mediaType == MessageType.AUDIO -> "Audio"
            mediaType == MessageType.DOCUMENT -> "Document"
            else -> content
        }
}

enum class MessageStatus {
    SENDING,
    SENT,
    DELIVERED,
    READ,
    FAILED
}
