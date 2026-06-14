package com.example.smartchat.domain.usecase.chat

import com.example.smartchat.domain.model.ChatMessage
import com.example.smartchat.domain.repository.ChatRepository
import com.example.smartchat.util.Resource
import javax.inject.Inject

class SendMessageUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(conversationId: String, content: String): Resource<ChatMessage> {
        if (content.isBlank()) {
            return Resource.Error("Message cannot be empty")
        }
        return chatRepository.sendMessage(conversationId, content.trim())
    }
}
