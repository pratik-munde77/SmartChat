package com.example.smartchat.data.repository

import com.example.smartchat.data.remote.api.AiApi
import com.example.smartchat.data.remote.dto.SmartReplyRequest
import com.example.smartchat.domain.model.SmartReply
import com.example.smartchat.domain.repository.AiRepository
import com.example.smartchat.util.Resource
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiRepositoryImpl @Inject constructor(
    private val aiApi: AiApi
) : AiRepository {

    override suspend fun getSmartReplies(
        conversationId: String,
        lastMessages: List<String>
    ): Resource<List<SmartReply>> = runCatching {
        aiApi.getSmartReplies(SmartReplyRequest(conversationId, lastMessages))
            .map { SmartReply(text = it.text, confidence = it.confidence) }
    }.fold(
        onSuccess = { Resource.Success(it) },
        onFailure = { Resource.Error(it.message ?: "Failed to get smart replies", it) }
    )
}
