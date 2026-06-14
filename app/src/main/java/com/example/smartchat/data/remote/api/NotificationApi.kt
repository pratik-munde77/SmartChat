package com.example.smartchat.data.remote.api

import com.example.smartchat.data.remote.dto.RegisterDeviceTokenRequest
import retrofit2.http.Body
import retrofit2.http.POST

interface NotificationApi {
    @POST("notifications/device-token")
    suspend fun registerDeviceToken(@Body request: RegisterDeviceTokenRequest)
}
