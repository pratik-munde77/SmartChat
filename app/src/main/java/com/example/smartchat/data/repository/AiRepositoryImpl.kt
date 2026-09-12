package com.example.smartchat.data.repository

import com.example.smartchat.data.remote.api.AiApi
import com.example.smartchat.data.remote.dto.SmartReplyRequest
import com.example.smartchat.domain.model.SmartReply
import com.example.smartchat.domain.repository.AiRepository
import com.example.smartchat.util.Resource
import com.google.firebase.auth.FirebaseAuth
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiRepositoryImpl @Inject constructor(
    private val aiApi: AiApi,
    private val auth: FirebaseAuth,
    @javax.inject.Named("smartReplyBaseUrl") private val baseUrl: String,
    @javax.inject.Named("smartReplyTestMode") private val testMode: Boolean = false
) : AiRepository {
    private val cache = object : LinkedHashMap<String, Pair<Long, List<SmartReply>>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Long, List<SmartReply>>>?) = size > 32
    }
    override suspend fun getSmartReplies(conversationId: String, lastMessages: List<String>): Resource<List<SmartReply>> {
        if (lastMessages.isEmpty()) return Resource.Success(emptyList())
        if (testMode) return Resource.Success(TestReplyGenerator.generate(lastMessages))
        val host = runCatching { java.net.URI(baseUrl).host }.getOrNull()
        if (host.isNullOrBlank() || host == "localhost" || host == "127.0.0.1" || host == "[::1]")
            return Resource.Error("Smart replies have not been set up for this app yet.")
        val owner = auth.currentUser?.uid ?: return Resource.Error("Please sign in again.")
        val key = owner + conversationId + lastMessages.takeLast(4).joinToString("\u0000")
        synchronized(cache) { cache[key]?.let { if (System.currentTimeMillis() - it.first < 300_000) return Resource.Success(it.second) } }
        return com.example.smartchat.util.smartReplyRequest {
            val replies = aiApi.getSmartReplies(SmartReplyRequest(conversationId))
                .mapNotNull { dto -> dto.text?.trim()?.takeIf { it.isNotEmpty() && it.length <= 160 }?.let { SmartReply(it) } }
                .distinctBy { it.text.lowercase() }.take(3)
            if (replies.isEmpty()) throw com.example.smartchat.util.NoSmartRepliesException()
            if (auth.currentUser?.uid == owner) synchronized(cache) { cache[key] = System.currentTimeMillis() to replies }
            replies
        }
    }
}
