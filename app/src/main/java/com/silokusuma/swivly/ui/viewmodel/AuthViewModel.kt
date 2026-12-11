package com.silokusuma.swivly.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.silokusuma.swivly.data.local.SessionManager
import com.silokusuma.swivly.data.remote.UserDto
import com.silokusuma.swivly.data.repository.ApiResult
import com.silokusuma.swivly.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class SessionDestination {
    data object Loading : SessionDestination()
    data object Onboarding : SessionDestination()
    data object Auth : SessionDestination()
    data object Home : SessionDestination()
}

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val infoMessage: String? = null,
    val alertNonce: Long = 0L,
    val resetStepActive: Boolean = false,
    val resetCompleted: Boolean = false,
    val currentUser: UserDto? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _sessionDestination = MutableStateFlow<SessionDestination>(SessionDestination.Loading)
    val sessionDestination: StateFlow<SessionDestination> = _sessionDestination.asStateFlow()

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        bootstrapSession()
    }

    fun bootstrapSession() {
        viewModelScope.launch {
            _sessionDestination.value = SessionDestination.Loading
            val token = sessionManager.getToken()
            val onboardingDone = sessionManager.onboardingDoneFlow.first()

            if (token.isNullOrBlank()) {
                _sessionDestination.value = if (onboardingDone) SessionDestination.Auth else SessionDestination.Onboarding
                return@launch
            }

            when (val res = authRepository.fetchMe()) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(currentUser = res.data) }
                    _sessionDestination.value = SessionDestination.Home
                }
                is ApiResult.Error -> {
                    if (res.code == 401) {
                        sessionManager.clearSession()
                        _sessionDestination.value = SessionDestination.Auth
                    } else {
                        // Offline resilience: allow entering Home if token exists; screens show retry state
                        _sessionDestination.value = SessionDestination.Home
                    }
                }
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            sessionManager.setOnboardingDone(true)
            _sessionDestination.value = SessionDestination.Auth
        }
    }

    fun login(identifier: String, password: String) {
        val localErrors = mutableMapOf<String, String>()
        if (identifier.isBlank()) localErrors["identifier"] = "Email atau username wajib diisi."
        if (password.isBlank()) localErrors["password"] = "Password wajib diisi."
        if (localErrors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = localErrors, errorMessage = null, alertNonce = System.nanoTime()) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, fieldErrors = emptyMap()) }
            when (val res = authRepository.login(identifier, password)) {
                is ApiResult.Success -> {
                    sessionManager.setOnboardingDone(true)
                    _uiState.update { it.copy(isLoading = false, currentUser = res.data.user) }
                    _sessionDestination.value = SessionDestination.Home
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = res.message,
                            fieldErrors = res.fieldErrors,
                            alertNonce = System.nanoTime()
                        )
                    }
                }
            }
        }
    }

    fun register(name: String, username: String, email: String, password: String) {
        val localErrors = mutableMapOf<String, String>()
        if (name.trim().length < 2) localErrors["name"] = "Nama minimal 2 karakter."
        if (!username.trim().matches(Regex("^[a-zA-Z0-9_]{3,24}$"))) {
            localErrors["username"] = "Username 3-24 karakter (huruf, angka, underscore)."
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            localErrors["email"] = "Format email tidak valid."
        }
        if (password.length < 8) localErrors["password"] = "Password minimal 8 karakter."

        if (localErrors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = localErrors, errorMessage = null, alertNonce = System.nanoTime()) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, fieldErrors = emptyMap()) }
            when (val res = authRepository.register(name, username, email, password)) {
                is ApiResult.Success -> {
                    sessionManager.setOnboardingDone(true)
                    _uiState.update { it.copy(isLoading = false, currentUser = res.data.user) }
                    _sessionDestination.value = SessionDestination.Home
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = res.message,
                            fieldErrors = res.fieldErrors,
                            alertNonce = System.nanoTime()
                        )
                    }
                }
            }
        }
    }

    fun requestForgotPassword(email: String) {
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            _uiState.update { it.copy(fieldErrors = mapOf("email" to "Masukkan email yang valid."), alertNonce = System.nanoTime()) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null, fieldErrors = emptyMap()) }
            when (val res = authRepository.forgotPassword(email)) {
                is ApiResult.Success -> {
                    val info = if (res.data.mailServiceAvailable) {
                        "Jika email terdaftar, token reset telah dikirim ke inbox Anda."
                    } else {
                        "Permintaan dicatat. Jika email terdaftar dan layanan mail aktif pada server, token reset akan dikirim."
                    }
                    _uiState.update { it.copy(isLoading = false, infoMessage = info, resetStepActive = true, alertNonce = System.nanoTime()) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = res.message, fieldErrors = res.fieldErrors, alertNonce = System.nanoTime()) }
                }
            }
        }
    }

    fun resetPassword(token: String, newPassword: String) {
        val localErrors = mutableMapOf<String, String>()
        if (token.isBlank()) localErrors["token"] = "Token reset wajib diisi."
        if (newPassword.length < 8) localErrors["password"] = "Password baru minimal 8 karakter."
        if (localErrors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = localErrors, alertNonce = System.nanoTime()) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, fieldErrors = emptyMap()) }
            when (val res = authRepository.resetPassword(token, newPassword)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = res.message,
                            resetCompleted = true,
                            alertNonce = System.nanoTime()
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = res.message, fieldErrors = res.fieldErrors, alertNonce = System.nanoTime()) }
                }
            }
        }
    }

    fun clearTransientMessages() {
        _uiState.update {
            it.copy(errorMessage = null, infoMessage = null, fieldErrors = emptyMap(), resetCompleted = false)
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.update { AuthUiState() }
            _sessionDestination.value = SessionDestination.Auth
        }
    }

    fun handleUnauthorized() {
        viewModelScope.launch {
            sessionManager.clearSession()
            _uiState.update { AuthUiState(errorMessage = "Sesi Anda telah berakhir. Silakan masuk kembali.") }
            _sessionDestination.value = SessionDestination.Auth
        }
    }
}
