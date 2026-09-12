package com.example.smartchat.data.repository

import android.content.Context
import android.net.Uri
import com.example.smartchat.domain.repository.MediaRepository
import com.example.smartchat.domain.repository.UploadedMedia
import com.example.smartchat.util.imageUploadRequest
import com.example.smartchat.util.readImageBytes
import com.example.smartchat.util.InvalidImageException
import com.example.smartchat.util.Resource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.example.smartchat.data.remote.MediaStorageConfig
import com.example.smartchat.data.remote.api.MediaApi
import com.example.smartchat.util.MediaServiceException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val mediaApi: MediaApi,
    private val config: MediaStorageConfig,
    private val auth: FirebaseAuth,
    private val database: FirebaseDatabase
) : MediaRepository {
    override suspend fun uploadImage(conversationId: String, uri: Uri): Resource<UploadedMedia> {
        if (auth.currentUser == null) return Resource.Error("Sign in again before uploading a photo.")
        if (!config.configured) return Resource.Error("Free photo storage has not been connected yet. Configure the Supabase project settings.")
        return imageUploadRequest {
            val uid = requireNotNull(auth.currentUser?.uid)
            require(conversationId.matches(Regex("[A-Za-z0-9_-]{1,128}")))
            val folder = if (conversationId == "profiles") listOf("profiles", uid) else {
                val participants = database.getReference("conversations").child(conversationId).child("participantIds").get().await()
                    .children.filter { it.getValue(Boolean::class.java) == true }.mapNotNull { it.key }
                if (participants.size != 2 || uid !in participants) throw MediaServiceException("This chat is unavailable for photo sharing.")
                listOf("chats", uid, participants.first { it != uid })
            }
            val (bytes, mimeType) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val bytes = context.contentResolver.openInputStream(uri)?.use { readImageBytes(it) }
                    ?: throw InvalidImageException()
                val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                if (options.outWidth <= 0 || options.outHeight <= 0) throw InvalidImageException()
                val mime = options.outMimeType ?: context.contentResolver.getType(uri)
                if (mime == null || !mime.startsWith("image/")) throw InvalidImageException()
                bytes to mime
            }
            if (auth.currentUser?.uid != uid) throw MediaServiceException("Your account changed. Select the photo again.")
            val path = folder + UUID.randomUUID().toString()
            val response = mediaApi.upload(config.objectUrl(path, false).toString(), bytes.toRequestBody(mimeType.toMediaType()))
            if (!response.isSuccessful) {
                response.errorBody()?.close()
                throw MediaServiceException(com.example.smartchat.util.mediaServiceError(response.code()))
            }
            if (auth.currentUser?.uid != uid) throw MediaServiceException("Your account changed. Select the photo again.")
            UploadedMedia(config.objectUrl(path, true).toString(), mimeType)
        }
    }
}
