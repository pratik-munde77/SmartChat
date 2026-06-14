package com.example.smartchat.domain.repository

import android.net.Uri
import com.example.smartchat.util.Resource

interface MediaRepository {
    suspend fun uploadImage(conversationId: String, uri: Uri): Resource<UploadedMedia>
}

data class UploadedMedia(
    val url: String,
    val mimeType: String
)
