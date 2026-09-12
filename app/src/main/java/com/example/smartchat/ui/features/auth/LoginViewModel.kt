package com.example.smartchat.ui.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartchat.domain.usecase.auth.LoginUseCase
import com.example.smartchat.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val idToken: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    fun onIdTokenReceived(token: String) {
        _uiState.update { it.copy(idToken = token, error = null) }
    }

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, error = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, error = null) }
    }

    fun login(onSuccess: () -> Unit) {
        if (_uiState.value.isLoading) return
        val state = _uiState.value
        if (state.idToken.isBlank() && (state.email.isBlank() || state.password.isBlank())) {
            _uiState.update { it.copy(error = "Please enter credentials or sign in with Google") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = loginUseCase(state.email, state.password, state.idToken.ifBlank { null })) {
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

    fun onError(message: String) { _uiState.update { it.copy(error = message, isLoading = false, idToken = "") } }
}
