package com.example.smartchat.ui.features.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartchat.domain.model.Conversation
import com.example.smartchat.domain.repository.ChatRepository
import com.example.smartchat.domain.repository.NotificationRepository
import com.example.smartchat.domain.usecase.auth.LogoutUseCase
import com.example.smartchat.domain.usecase.chat.GetConversationsUseCase
import com.example.smartchat.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConversationListUiState(
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ConversationListViewModel @Inject constructor(
    getConversationsUseCase: GetConversationsUseCase,
    private val chatRepository: ChatRepository,
    private val notificationRepository: NotificationRepository,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    val conversations = getConversationsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uiState = MutableStateFlow(ConversationListUiState())
    val uiState = _uiState.asStateFlow()

    init {
        refresh()
        chatRepository.connectWebSocket()
        viewModelScope.launch { notificationRepository.registerDeviceToken() }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = chatRepository.refreshConversations()) {
                is Resource.Success -> _uiState.update { it.copy(isLoading = false) }
                is Resource.Error -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }
                Resource.Loading -> Unit
            }
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            chatRepository.disconnectWebSocket()
            logoutUseCase()
            onLoggedOut()
        }
    }

    override fun onCleared() {
        super.onCleared()
        chatRepository.disconnectWebSocket()
    }
}
