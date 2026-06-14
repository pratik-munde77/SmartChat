package com.example.smartchat.data.repository

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.example.smartchat.domain.repository.MediaRepository
import com.example.smartchat.domain.repository.UploadedMedia
import com.example.smartchat.util.Resource
import com.google.firebase.storage.FirebaseStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firebaseStorage: FirebaseStorage
) : MediaRepository {

    override suspend fun uploadImage(conversationId: String, uri: Uri): Resource<UploadedMedia> =
        runCatching {
            val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
            val extension = MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mimeType) ?: "jpg"
            val path = "conversations/$conversationId/${UUID.randomUUID()}.$extension"
            val reference = firebaseStorage.reference.child(path)

            context.contentResolver.openInputStream(uri).use { stream ->
                requireNotNull(stream) { "Unable to read selected image" }
                reference.putStream(stream).await()
            }

            val downloadUrl = reference.downloadUrl.await().toString()
            UploadedMedia(url = downloadUrl, mimeType = mimeType)
        }.fold(
            onSuccess = { Resource.Success(it) },
            onFailure = { Resource.Error(it.message ?: "Failed to upload image", it) }
        )
}
