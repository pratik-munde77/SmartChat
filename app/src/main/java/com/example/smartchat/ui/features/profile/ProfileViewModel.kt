package com.example.smartchat.ui.features.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartchat.domain.model.User
import com.example.smartchat.domain.repository.AuthRepository
import com.example.smartchat.domain.repository.MediaRepository
import com.example.smartchat.domain.repository.UserRepository
import com.example.smartchat.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val user: User? = null,
    val displayName: String = "",
    val status: String = "",
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val mediaRepository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadUserProfile()
    }

    private fun loadUserProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val userId = authRepository.userId.first()
            if (userId != null) {
                when (val result = userRepository.getUserById(userId)) {
                    is Resource.Success -> {
                        _uiState.update { 
                            it.copy(
                                user = result.data,
                                displayName = result.data.displayName,
                                status = result.data.status.orEmpty(),
                                isLoading = false
                            ) 
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(isLoading = false, error = result.message) }
                    }
                    else -> Unit
                }
            } else {
                _uiState.update { it.copy(isLoading = false, error = "User not logged in") }
            }
        }
    }

    fun onDisplayNameChange(newName: String) {
        _uiState.update { it.copy(displayName = newName.take(100)) }
    }
    fun onStatusChange(status: String) { _uiState.update { it.copy(status = status.take(200)) } }

    fun updateProfile() {
        if (_uiState.value.isUpdating) return
        viewModelScope.launch {
            val userId = authRepository.userId.first() ?: return@launch
            _uiState.update { it.copy(isUpdating = true, error = null, successMessage = null) }
            
            val result = userRepository.updateUserProfile(
                userId = userId,
                displayName = _uiState.value.displayName,
                avatarUrl = null,
                status = _uiState.value.status
            )
            
            when (result) {
                is Resource.Success -> {
                    _uiState.update { 
                        it.copy(
                            isUpdating = false, 
                            successMessage = "Profile updated successfully",
                            user = it.user?.copy(displayName = it.displayName)
                        ) 
                    }
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(isUpdating = false, error = result.message) }
                }
                else -> Unit
            }
        }
    }

    fun updateAvatar(uri: Uri) {
        if (_uiState.value.isUpdating) return
        viewModelScope.launch {
            val userId = authRepository.userId.first() ?: return@launch
            _uiState.update { it.copy(isUpdating = true, error = null, successMessage = null) }
            
            when (val uploadResult = mediaRepository.uploadImage("profiles", uri)) {
                is Resource.Success -> {
                    val updateResult = userRepository.updateUserProfile(
                        userId = userId,
                        displayName = null,
                        avatarUrl = uploadResult.data.url
                    )
                    when (updateResult) {
                        is Resource.Success -> {
                            _uiState.update { 
                                it.copy(
                                    isUpdating = false,
                                    successMessage = "Profile picture updated",
                                    user = it.user?.copy(avatarUrl = uploadResult.data.url)
                                ) 
                            }
                        }
                        is Resource.Error -> {
                            _uiState.update { it.copy(isUpdating = false, error = updateResult.message) }
                        }
                        else -> Unit
                    }
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(isUpdating = false, error = uploadResult.message) }
                }
                else -> Unit
            }
        }
    }

    fun logout(onLogout: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onLogout()
        }
    }
}
