package com.example.smartchat.ui.features.chat

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartchat.domain.model.*
import com.example.smartchat.domain.repository.ChatRepository
import com.example.smartchat.domain.repository.MediaRepository
import com.example.smartchat.domain.usecase.ai.GetSmartRepliesUseCase
import com.example.smartchat.domain.usecase.chat.SendMediaMessageUseCase
import com.example.smartchat.domain.usecase.chat.SendMessageUseCase
import com.example.smartchat.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject

data class ChatUiState(
    val input: String = "",
    val isSending: Boolean = false,
    val isUploadingMedia: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingReplies: Boolean = false,
    val replyError: String? = null,
    val error: String? = null,
    val canLoadMore: Boolean = true,
    val isHistory: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val sendMessageUseCase: SendMessageUseCase,
    private val sendMediaMessageUseCase: SendMediaMessageUseCase,
    private val getSmartRepliesUseCase: GetSmartRepliesUseCase,
    private val mediaRepository: MediaRepository,
    private val chatRepository: ChatRepository,
    private val presence: com.example.smartchat.data.repository.PresenceManager
) : ViewModel() {
    private val conversationId = savedStateHandle.get<String>("conversationId").orEmpty()
    private val title = savedStateHandle.get<String>("title") ?: "Other participant"
    private val _uiState = MutableStateFlow(ChatUiState(input = savedStateHandle["draft"] ?: ""))
    val uiState = _uiState.asStateFlow()
    private val _smartReplies = MutableStateFlow<List<SmartReply>>(emptyList())
    val smartReplies = _smartReplies.asStateFlow()
    val participant = chatRepository.observeParticipant(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), null)
    val connected = presence.isConnected
    private val page = MutableStateFlow<Pair<Long, String>?>(null)
    private val refreshVersion = MutableStateFlow(0)
    private val active = MutableStateFlow(false)
    private var replyJob: Job? = null
    private var lastContext: List<String> = emptyList()
    private val acknowledged = mutableSetOf<String>()
    private var visibleIds: List<String> = emptyList()
    val messages = combine(page, refreshVersion) { cursor, _ -> cursor }.flatMapLatest { cursor ->
        chatRepository.observeMessages(conversationId, 100, cursor?.first, cursor?.second)
            .onEach { _uiState.update { state -> state.copy(isLoading = false, canLoadMore = it.size >= 100, isHistory = cursor != null) } }
            .catch { _uiState.update { it.copy(isLoading = false, error = "Unable to load messages. Please retry.") } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), emptyList())

    init {
        viewModelScope.launch { connected.collect { if (it && active.value) markVisible(visibleIds) } }
        viewModelScope.launch {
            chatRepository.errors.collect { error -> if (error != null) _uiState.update { it.copy(error = error, isLoading = false) } }
        }
        viewModelScope.launch {
            combine(active, page) { visible, cursor -> visible && cursor == null }
                .flatMapLatest { visible -> if (visible) messages.map { context(it) } else flowOf(emptyList()) }
                .distinctUntilChanged().collect { context ->
                    replyJob?.cancel()
                    _smartReplies.value = emptyList()
                    _uiState.update { it.copy(isLoadingReplies = false, replyError = null) }
                    lastContext = context
                    if (context.isNotEmpty()) {
                        generate(context)
                    }
                }
        }
    }

    private fun context(messages: List<ChatMessage>): List<String> =
        messages.filter { it.content.isNotBlank() && it.status != MessageStatus.FAILED && it.status != MessageStatus.SENDING }
            .takeLast(4).map {
                val who = if (it.isFromMe) "Me" else title
                "$who: ${it.content.take(4000)}"
            }

    fun setActive(value: Boolean) {
        active.value = value
        if (value) presence.activeConversation = conversationId
        else if (presence.activeConversation == conversationId) presence.activeConversation = null
    }
    fun onInputChange(value: String) {
        savedStateHandle["draft"] = value.take(4000)
        _uiState.update { it.copy(input = value.take(4000), error = null) }
    }
    fun loadMore() {
        if (!_uiState.value.canLoadMore) return
        messages.value.firstOrNull()?.let { page.value = it.sentAt to it.id; acknowledged.clear() }
    }
    fun showLatest() { page.value = null; acknowledged.clear() }
    fun retry() {
        _uiState.update { it.copy(error = null, isLoading = true) }
        viewModelScope.launch {
            when (val result = chatRepository.refreshMessages(conversationId)) {
                is Resource.Error -> _uiState.update { it.copy(error = result.message, isLoading = false) }
                else -> _uiState.update { it.copy(isLoading = false) }
            }
            refreshVersion.value++
        }
    }
    fun markVisible(ids: List<String>) {
        visibleIds = ids
        if (!active.value) return
        val incoming = messages.value.filter { it.id in ids && !it.isFromMe && it.status != MessageStatus.READ && it.id !in acknowledged }.map { it.id }
        if (incoming.isEmpty()) return
        acknowledged.addAll(incoming)
        viewModelScope.launch {
            if (chatRepository.markAsRead(conversationId, incoming) is Resource.Error) acknowledged.removeAll(incoming.toSet())
        }
    }
    fun sendMessage() {
        val text = _uiState.value.input.trim()
        if (text.isEmpty() || _uiState.value.isSending || _uiState.value.isUploadingMedia) return
        _uiState.update { it.copy(isSending = true, error = null) }
        viewModelScope.launch {
            try {
                when (val result = sendMessageUseCase(conversationId, text)) {
                    is Resource.Success -> if (_uiState.value.input.trim() == text) onInputChange("")
                    is Resource.Error -> _uiState.update { it.copy(error = result.message) }
                    else -> Unit
                }
            } finally { _uiState.update { it.copy(isSending = false) } }
        }
    }
    fun sendImage(uri: Uri) {
        if (_uiState.value.isSending || _uiState.value.isUploadingMedia) return
        val caption = _uiState.value.input.trim()
        _uiState.update { it.copy(isUploadingMedia = true, error = null) }
        viewModelScope.launch {
            try {
                when (val upload = mediaRepository.uploadImage(conversationId, uri)) {
                    is Resource.Success -> when (val result = sendMediaMessageUseCase(conversationId, upload.data.url, upload.data.mimeType, caption.ifBlank { null })) {
                        is Resource.Success -> if (_uiState.value.input.trim() == caption) onInputChange("")
                        is Resource.Error -> _uiState.update { it.copy(error = result.message) }
                        else -> Unit
                    }
                    is Resource.Error -> _uiState.update { it.copy(error = upload.message) }
                    else -> Unit
                }
            } finally { _uiState.update { it.copy(isUploadingMedia = false) } }
        }
    }
    fun refreshSmartReplies() {
        if (active.value && page.value == null && lastContext.isNotEmpty()) generate(lastContext)
    }
    private fun generate(context: List<String>) {
        replyJob?.cancel()
        replyJob = viewModelScope.launch {
            delay(500)
            _uiState.update { it.copy(isLoadingReplies = true, replyError = null) }
            try {
                when (val result = getSmartRepliesUseCase(conversationId, context)) {
                    is Resource.Success -> _smartReplies.value = result.data
                    is Resource.Error -> _uiState.update { it.copy(replyError = result.message) }
                    else -> Unit
                }
            } finally { _uiState.update { it.copy(isLoadingReplies = false) } }
        }
    }
}
