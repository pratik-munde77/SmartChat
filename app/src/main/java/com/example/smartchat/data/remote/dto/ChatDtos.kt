package com.example.smartchat.data.remote.dto

data class SmartReplyRequest(val conversationId: String)
data class SmartReplyDto(val text: String?, val confidence: Float = 1f)
