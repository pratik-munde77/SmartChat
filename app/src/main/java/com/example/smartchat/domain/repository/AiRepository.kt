package com.example.smartchat.domain.repository

import com.example.smartchat.domain.model.SmartReply
import com.example.smartchat.util.Resource

interface AiRepository {
    suspend fun getSmartReplies(conversationId: String, lastMessages: List<String>): Resource<List<SmartReply>>
}
