package com.example.smartchat.domain.usecase.chat

import com.example.smartchat.domain.model.ChatMessage
import com.example.smartchat.domain.repository.ChatRepository
import com.example.smartchat.util.Resource
import javax.inject.Inject

class SendMediaMessageUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(
        conversationId: String,
        mediaUrl: String,
        mimeType: String,
        caption: String? = null,
        mediaType: String = "IMAGE"
    ): Resource<ChatMessage> {
        if (mediaUrl.isBlank()) {
            return Resource.Error("Media URL is required")
        }
        return chatRepository.sendMediaMessage(
            conversationId = conversationId,
            content = caption,
            mediaUrl = mediaUrl,
            mediaType = mediaType,
            mimeType = mimeType
        )
    }
}
