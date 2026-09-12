package com.example.smartchat

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import javax.inject.Named
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@HiltAndroidApp
class SmartChatApp : Application(), coil.ImageLoaderFactory {
    @Inject @Named("mediaClient") lateinit var mediaClient: okhttp3.OkHttpClient
    @Inject lateinit var mediaConfig: com.example.smartchat.data.remote.MediaStorageConfig
    @Inject lateinit var auth: com.google.firebase.auth.FirebaseAuth

    override fun newImageLoader(): coil.ImageLoader = coil.ImageLoader.Builder(this)
        .okHttpClient(mediaClient)
        .components {
            add(object : coil.intercept.Interceptor {
                override suspend fun intercept(chain: coil.intercept.Interceptor.Chain): coil.request.ImageResult {
                    val request = chain.request
                    val url = request.data.toString().toHttpUrlOrNull()
                    if (url != null && mediaConfig.owns(url)) {
                        // Keep private-image cache entries isolated when accounts change.
                        val key = "${auth.currentUser?.uid ?: "signed-out"}|$url"
                        return chain.proceed(request.newBuilder().memoryCacheKey(key).diskCacheKey(key).build())
                    }
                    return chain.proceed(request)
                }
            })
        }.build()
}
