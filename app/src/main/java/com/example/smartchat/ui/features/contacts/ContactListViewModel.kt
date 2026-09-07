package com.example.smartchat.ui.features.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartchat.domain.model.User
import com.example.smartchat.domain.repository.ChatRepository
import com.example.smartchat.domain.repository.UserRepository
import com.example.smartchat.domain.repository.AuthRepository
import com.example.smartchat.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContactListUiState(
    val contacts: List<User> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ContactListViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val chatRepository: ChatRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactListUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadContacts()
    }

    private fun loadContacts() {
        userRepository.getAllUsers().onEach { resource ->
            when (resource) {
                is Resource.Success -> {
                    val currentUserId = authRepository.currentUser.first()?.id
                    val otherUsers = resource.data?.filter { it.id != currentUserId } ?: emptyList()
                    _uiState.update { it.copy(contacts = otherUsers, isLoading = false) }
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(error = resource.message, isLoading = false) }
                }
                is Resource.Loading -> {
                    _uiState.update { it.copy(isLoading = true) }
                }
            }
        }.launchIn(viewModelScope)
    }

    fun startConversation(user: User, onSuccess: (String, String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = chatRepository.createConversation(listOf(user.id), user.displayName)
            _uiState.update { it.copy(isLoading = false) }
            if (result is Resource.Success && result.data != null) {
                onSuccess(result.data.id, result.data.title)
            } else {
                _uiState.update { it.copy(error = result.message ?: "Failed to start conversation") }
            }
        }
    }
}
