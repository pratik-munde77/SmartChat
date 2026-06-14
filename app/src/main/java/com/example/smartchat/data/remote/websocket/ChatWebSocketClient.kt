package com.example.smartchat.data.remote.websocket

import android.util.Log
import com.example.smartchat.BuildConfig
import com.example.smartchat.data.local.TokenDataStore
import com.example.smartchat.data.remote.dto.MessageDto
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatWebSocketClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val tokenDataStore: TokenDataStore,
    private val gson: Gson
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var webSocket: WebSocket? = null

    private val _incomingMessages = MutableSharedFlow<MessageDto>(extraBufferCapacity = 64)
    val incomingMessages: SharedFlow<MessageDto> = _incomingMessages.asSharedFlow()

    fun connect() {
        if (webSocket != null) return

        val token = runBlocking { tokenDataStore.getAccessToken() } ?: return
        val request = Request.Builder()
            .url("${BuildConfig.WS_BASE_URL}?token=$token")
            .build()

        webSocket = okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    gson.fromJson(text, MessageDto::class.java)
                }.onSuccess { message ->
                    scope.launch { _incomingMessages.emit(message) }
                }.onFailure {
                    Log.w(TAG, "Failed to parse WebSocket message", it)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e(TAG, "WebSocket failure", t)
                disconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "WebSocket closed: $reason")
            }
        })
    }

    fun disconnect() {
        webSocket?.close(NORMAL_CLOSE_CODE, "Client disconnect")
        webSocket = null
    }

    companion object {
        private const val TAG = "ChatWebSocket"
        private const val NORMAL_CLOSE_CODE = 1000
    }
}
