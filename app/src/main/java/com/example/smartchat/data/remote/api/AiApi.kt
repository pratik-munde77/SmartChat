package com.example.smartchat.data.remote.api

import com.example.smartchat.data.remote.dto.SmartReplyDto
import com.example.smartchat.data.remote.dto.SmartReplyRequest
import retrofit2.http.Body
import retrofit2.http.POST

interface AiApi {
    @POST("ai/smart-replies")
    suspend fun getSmartReplies(@Body request: SmartReplyRequest): List<SmartReplyDto>
}
