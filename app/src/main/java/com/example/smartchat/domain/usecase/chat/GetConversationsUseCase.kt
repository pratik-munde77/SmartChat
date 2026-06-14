package com.example.smartchat.domain.usecase.chat

import com.example.smartchat.domain.model.Conversation
import com.example.smartchat.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetConversationsUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    operator fun invoke(): Flow<List<Conversation>> = chatRepository.observeConversations()
}
