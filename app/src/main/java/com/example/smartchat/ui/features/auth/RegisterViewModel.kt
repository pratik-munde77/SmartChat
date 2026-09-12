package com.example.smartchat.ui.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartchat.domain.usecase.auth.RegisterUseCase
import com.example.smartchat.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RegisterUiState(
    val idToken: String = "",
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val registerUseCase: RegisterUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState = _uiState.asStateFlow()

    fun onIdTokenReceived(token: String) {
        _uiState.update { it.copy(idToken = token, error = null) }
    }

    fun onDisplayNameChange(value: String) {
        _uiState.update { it.copy(displayName = value, error = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, error = null) }
    }

    fun onError(message: String) {
        _uiState.update { it.copy(error = message, isLoading = false) }
    }

    fun register(onSuccess: () -> Unit) {
        if (_uiState.value.isLoading) return
        val state = _uiState.value
        if (state.idToken.isBlank() && (state.email.isBlank() || state.password.isBlank())) {
            _uiState.update { it.copy(error = "Please enter credentials or sign in with Google") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = registerUseCase(
                email = state.email,
                password = state.password,
                displayName = state.displayName,
                idToken = state.idToken.ifBlank { null }
            )) {
                is Resource.Success -> {
                    _uiState.update { it.copy(isLoading = false, password = "", idToken = "") }
                    onSuccess()
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(isLoading = false, idToken = "", error = result.message) }
                }
                Resource.Loading -> Unit
            }
        }
    }
}
