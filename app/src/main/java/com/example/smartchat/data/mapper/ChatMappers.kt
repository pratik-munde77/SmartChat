package com.example.smartchat.data.mapper

import com.example.smartchat.data.local.entity.ConversationEntity
import com.example.smartchat.data.local.entity.MessageEntity
import com.example.smartchat.domain.model.ChatMessage
import com.example.smartchat.domain.model.Conversation
import com.example.smartchat.domain.model.MessageStatus
import com.example.smartchat.domain.model.MessageType

fun ConversationEntity.toDomain() = Conversation(id, title, participantIds.split(",").filter { it.isNotBlank() },
    lastMessagePreview, lastMessageAt, unreadCount, avatarUrl)

fun MessageEntity.toDomain() = ChatMessage(id, conversationId, senderId, content, sentAt, isFromMe,
    runCatching { MessageStatus.valueOf(status) }.getOrDefault(MessageStatus.SENT),
    mediaUrl, MessageType.from(mediaType), mimeType)
