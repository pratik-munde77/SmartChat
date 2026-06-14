package com.example.smartchat.domain.usecase.chat

import com.example.smartchat.domain.model.ChatMessage
import com.example.smartchat.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetMessagesUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    operator fun invoke(conversationId: String): Flow<List<ChatMessage>> =
        chatRepository.observeMessages(conversationId)
}
