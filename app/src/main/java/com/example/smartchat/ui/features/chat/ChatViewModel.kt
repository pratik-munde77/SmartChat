package com.example.smartchat.ui.features.chat

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartchat.domain.model.SmartReply
import com.example.smartchat.domain.repository.ChatRepository
import com.example.smartchat.domain.repository.MediaRepository
import com.example.smartchat.domain.usecase.ai.GetSmartRepliesUseCase
import com.example.smartchat.domain.usecase.chat.GetMessagesUseCase
import com.example.smartchat.domain.usecase.chat.SendMediaMessageUseCase
import com.example.smartchat.domain.usecase.chat.SendMessageUseCase
import com.example.smartchat.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val input: String = "",
    val isSending: Boolean = false,
    val isUploadingMedia: Boolean = false,
    val isLoadingReplies: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getMessagesUseCase: GetMessagesUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val sendMediaMessageUseCase: SendMediaMessageUseCase,
    private val getSmartRepliesUseCase: GetSmartRepliesUseCase,
    private val mediaRepository: MediaRepository,
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val conversationId: String = savedStateHandle.get<String>("conversationId").orEmpty()

    val messages = getMessagesUseCase(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _smartReplies = MutableStateFlow<List<SmartReply>>(emptyList())
    val smartReplies = _smartReplies.asStateFlow()

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadMessages()
    }

    private fun loadMessages() {
        viewModelScope.launch {
            chatRepository.refreshMessages(conversationId)
            chatRepository.markAsRead(conversationId)
            refreshSmartReplies()
        }
    }

    fun onInputChange(value: String) {
        _uiState.update { it.copy(input = value, error = null) }
    }

    fun sendMessage(content: String? = null) {
        val text = (content ?: _uiState.value.input).trim()
        if (text.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, error = null) }
            when (val result = sendMessageUseCase(conversationId, text)) {
                is Resource.Success -> {
                    _uiState.update { it.copy(input = "", isSending = false) }
                    refreshSmartReplies()
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(isSending = false, error = result.message) }
                }
                Resource.Loading -> Unit
            }
        }
    }

    fun sendImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingMedia = true, error = null) }
            when (val upload = mediaRepository.uploadImage(conversationId, uri)) {
                is Resource.Success -> {
                    val caption = _uiState.value.input.trim().ifBlank { null }
                    when (val result = sendMediaMessageUseCase(
                        conversationId = conversationId,
                        mediaUrl = upload.data.url,
                        mimeType = upload.data.mimeType,
                        caption = caption
                    )) {
                        is Resource.Success -> {
                            _uiState.update { it.copy(input = "", isUploadingMedia = false) }
                            refreshSmartReplies()
                        }
                        is Resource.Error -> {
                            _uiState.update {
                                it.copy(isUploadingMedia = false, error = result.message)
                            }
                        }
                        Resource.Loading -> Unit
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(isUploadingMedia = false, error = upload.message)
                    }
                }
                Resource.Loading -> Unit
            }
        }
    }

    fun refreshSmartReplies() {
        viewModelScope.launch {
            val recentMessages = messages.value
                .takeLast(5)
                .map { it.displayText }
                .filter { it.isNotBlank() }
            if (recentMessages.isEmpty()) {
                _smartReplies.value = defaultReplies()
                return@launch
            }
            _uiState.update { it.copy(isLoadingReplies = true) }
            when (val result = getSmartRepliesUseCase(conversationId, recentMessages)) {
                is Resource.Success -> {
                    _smartReplies.value = result.data.ifEmpty { defaultReplies() }
                }
                is Resource.Error -> {
                    _smartReplies.value = defaultReplies()
                }
                Resource.Loading -> Unit
            }
            _uiState.update { it.copy(isLoadingReplies = false) }
        }
    }

    private fun defaultReplies(): List<SmartReply> = listOf(
        SmartReply("Sounds good!"),
        SmartReply("I'll get back to you soon"),
        SmartReply("Thanks!")
    )
}
