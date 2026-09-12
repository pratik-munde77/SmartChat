package com.example.smartchat.ui.features.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartchat.domain.repository.ChatRepository
import com.example.smartchat.domain.repository.NotificationRepository
import com.example.smartchat.domain.usecase.auth.LogoutUseCase
import com.example.smartchat.domain.usecase.chat.GetConversationsUseCase
import com.example.smartchat.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConversationListUiState(val isLoading: Boolean = true, val error: String? = null)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ConversationListViewModel @Inject constructor(
    getConversationsUseCase: GetConversationsUseCase,
    private val chatRepository: ChatRepository,
    private val notificationRepository: NotificationRepository,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(ConversationListUiState())
    val uiState = _uiState.asStateFlow()
    private val refreshVersion = MutableStateFlow(0)
    val conversations = refreshVersion.flatMapLatest {
        getConversationsUseCase().onEach { _uiState.update { state -> state.copy(isLoading = false) } }
            .catch { _uiState.update { it.copy(isLoading = false, error = "Unable to load chats. Tap refresh to retry.") } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), emptyList())

    init {
        refresh()
        viewModelScope.launch { notificationRepository.registerDeviceToken() }
        viewModelScope.launch {
            chatRepository.errors.collect { error -> if (error != null) _uiState.update { it.copy(isLoading = false, error = error) } }
        }
    }
    fun refresh() {
        refreshVersion.value++
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = chatRepository.refreshConversations()) {
                is Resource.Error -> _uiState.update { it.copy(isLoading = false, error = result.message) }
                else -> _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
    fun logout(onLoggedOut: () -> Unit) { viewModelScope.launch { logoutUseCase(); onLoggedOut() } }
}
