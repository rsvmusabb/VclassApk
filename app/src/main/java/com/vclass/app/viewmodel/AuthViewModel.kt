package com.vclass.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vclass.app.data.local.SavedLogin
import com.vclass.app.data.local.SettingsRepository
import com.vclass.app.data.repository.MoodleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = true,
    val isLoggingIn: Boolean = false,
    val isLoggedIn: Boolean = false,
    val initialUsername: String = "",
    val rememberLogin: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepo = SettingsRepository(application)
    private val repository = MoodleRepository()

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        initializeAuthState()
    }

    fun initializeAuthState() {
        viewModelScope.launch {
            val savedLogin = settingsRepo.savedLogin.first()
            val token = savedLogin.token

            // If token is blank, show login screen
            if (token.isBlank()) {
                _uiState.value = AuthUiState(
                    isLoading = false,
                    isLoggedIn = false,
                    initialUsername = savedLogin.username,
                    rememberLogin = savedLogin.rememberLogin
                )
                return@launch
            }

            repository.useToken(token)
            MoodleRepository.setSessionToken(token)
            val tokenCheck = repository.getSiteInfo()
            if (tokenCheck.isSuccess) {
                MoodleRepository.setSessionToken(token)
                _uiState.value = AuthUiState(
                    isLoading = false,
                    isLoggedIn = true,
                    initialUsername = savedLogin.username,
                    rememberLogin = savedLogin.rememberLogin
                )
            } else {
                clearSessionInternal(
                    tokenCheck.exceptionOrNull()?.message ?: "Sesi login sudah tidak valid"
                )
                _uiState.value = AuthUiState(
                    isLoading = false,
                    isLoggedIn = false,
                    initialUsername = savedLogin.username,
                    rememberLogin = savedLogin.rememberLogin,
                    errorMessage = tokenCheck.exceptionOrNull()?.message ?: "Sesi login sudah tidak valid"
                )
            }
        }
    }

    fun login(username: String, password: String, rememberLogin: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoggingIn = true, errorMessage = null)
            val result = repository.login(username, password)
            result.onSuccess { token ->
                MoodleRepository.setSessionToken(token)
                settingsRepo.saveLogin(username, password, token, rememberLogin)
                _uiState.value = _uiState.value.copy(
                    isLoggingIn = false,
                    isLoggedIn = true,
                    initialUsername = username,
                    rememberLogin = rememberLogin
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isLoggingIn = false,
                    isLoggedIn = false,
                    errorMessage = error.message ?: "Login gagal"
                )
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            clearSessionInternal()
            _uiState.value = _uiState.value.copy(
                isLoggedIn = false,
                isLoggingIn = false
            )
        }
    }

    private suspend fun clearSessionInternal(message: String? = null) {
        settingsRepo.clearLogin(clearAccounts = false)
        MoodleRepository.setSessionToken("")
        if (message != null) {
            _uiState.value = _uiState.value.copy(errorMessage = message)
        }
    }
}

