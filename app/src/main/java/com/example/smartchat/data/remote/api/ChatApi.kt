package com.example.smartchat.data.remote.api

import com.example.smartchat.data.remote.dto.ConversationDto
import com.example.smartchat.data.remote.dto.CreateConversationRequest
import com.example.smartchat.data.remote.dto.MessageDto
import com.example.smartchat.data.remote.dto.SendMessageRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ChatApi {
    @GET("conversations")
    suspend fun getConversations(): List<ConversationDto>

    @POST("conversations")
    suspend fun createConversation(@Body request: CreateConversationRequest): ConversationDto

    @GET("conversations/{id}/messages")
    suspend fun getMessages(@Path("id") conversationId: String): List<MessageDto>

    @POST("conversations/{id}/messages")
    suspend fun sendMessage(
        @Path("id") conversationId: String,
        @Body request: SendMessageRequest
    ): MessageDto

    @POST("conversations/{id}/read")
    suspend fun markAsRead(@Path("id") conversationId: String)
}
