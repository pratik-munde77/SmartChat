package com.example.smartchat.data.mapper

import com.example.smartchat.data.local.entity.ConversationEntity
import com.example.smartchat.data.local.entity.MessageEntity
import com.example.smartchat.data.remote.dto.ConversationDto
import com.example.smartchat.data.remote.dto.MessageDto
import com.example.smartchat.data.remote.dto.UserDto
import com.example.smartchat.domain.model.ChatMessage
import com.example.smartchat.domain.model.Conversation
import com.example.smartchat.domain.model.MessageStatus
import com.example.smartchat.domain.model.MessageType
import com.example.smartchat.domain.model.User

fun UserDto.toDomain(): User = User(
    id = id,
    username = username,
    displayName = displayName,
    avatarUrl = avatarUrl,
    status = status
)

fun ConversationDto.toEntity(): ConversationEntity = ConversationEntity(
    id = id,
    title = title,
    participantIds = participantIds.joinToString(","),
    lastMessagePreview = lastMessagePreview,
    lastMessageAt = lastMessageAt,
    unreadCount = unreadCount,
    avatarUrl = avatarUrl
)

fun ConversationEntity.toDomain(): Conversation = Conversation(
    id = id,
    title = title,
    participantIds = participantIds.split(",").filter { it.isNotBlank() },
    lastMessagePreview = lastMessagePreview,
    lastMessageAt = lastMessageAt,
    unreadCount = unreadCount,
    avatarUrl = avatarUrl
)

fun MessageDto.toEntity(currentUserId: String): MessageEntity = MessageEntity(
    id = id,
    conversationId = conversationId,
    senderId = senderId,
    content = content,
    sentAt = sentAt,
    isFromMe = senderId == currentUserId,
    status = status,
    mediaUrl = mediaUrl,
    mediaType = mediaType ?: "TEXT",
    mimeType = mimeType
)

fun MessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    conversationId = conversationId,
    senderId = senderId,
    content = content,
    sentAt = sentAt,
    isFromMe = isFromMe,
    status = runCatching { MessageStatus.valueOf(status) }.getOrDefault(MessageStatus.SENT),
    mediaUrl = mediaUrl,
    mediaType = MessageType.from(mediaType),
    mimeType = mimeType
)
