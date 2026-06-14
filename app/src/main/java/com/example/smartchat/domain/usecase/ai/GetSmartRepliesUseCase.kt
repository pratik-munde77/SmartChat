package com.example.smartchat.domain.usecase.ai

import com.example.smartchat.domain.model.SmartReply
import com.example.smartchat.domain.repository.AiRepository
import com.example.smartchat.util.Resource
import javax.inject.Inject

class GetSmartRepliesUseCase @Inject constructor(
    private val aiRepository: AiRepository
) {
    suspend operator fun invoke(
        conversationId: String,
        lastMessages: List<String>
    ): Resource<List<SmartReply>> =
        aiRepository.getSmartReplies(conversationId, lastMessages)
}
