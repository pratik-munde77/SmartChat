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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContactListUiState(
    val query: String = "",
    val contacts: List<User> = emptyList(),
    val isLoading: Boolean = false,
    val openingUserId: String? = null,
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
    private var searchJob: kotlinx.coroutines.Job? = null

    init {
        loadContacts()
    }

    private fun loadContacts() {
        searchJob?.cancel()
        _uiState.update { it.copy(isLoading = true, error = null) }
        searchJob = viewModelScope.launch {
        kotlinx.coroutines.delay(300)
        val query = _uiState.value.query
        (if (query.isBlank()) userRepository.getAllUsers() else userRepository.searchUsers(query)).collect { resource ->
            when (resource) {
                is Resource.Success -> {
                    val currentUserId = authRepository.currentUser.first()?.id
                    val otherUsers = resource.data.filter { it.id != currentUserId }
                    _uiState.update { it.copy(contacts = otherUsers, isLoading = false, error = null) }
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(error = resource.message, isLoading = false) }
                }
                is Resource.Loading -> {
                    _uiState.update { it.copy(isLoading = true) }
                }
            }
        }
        }
    }

    fun search(query: String) {
        _uiState.update { it.copy(query = query.take(100), error = null) }
        loadContacts()
    }

    fun retry() = loadContacts()

    fun startConversation(user: User, onSuccess: (String, String) -> Unit) {
        if (_uiState.value.openingUserId != null) return
        _uiState.update { it.copy(openingUserId = user.id, error = null) }
        viewModelScope.launch {
            val result = try {
                chatRepository.createConversation(listOf(user.id), user.displayName)
            } finally {
                _uiState.update { it.copy(openingUserId = null) }
            }
            if (result is Resource.Success) {
                onSuccess(result.data.id, result.data.title)
            } else {
                _uiState.update { it.copy(error = (result as? Resource.Error)?.message ?: "Failed to start conversation") }
            }
        }
    }
}
