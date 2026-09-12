package com.example.smartchat.ui.root

import androidx.lifecycle.ViewModel
import com.example.smartchat.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    authRepository: AuthRepository,
    preferences: com.example.smartchat.data.local.TokenDataStore
) : ViewModel() {
    val isLoggedIn = authRepository.isLoggedIn
    val darkMode = preferences.darkMode
}
