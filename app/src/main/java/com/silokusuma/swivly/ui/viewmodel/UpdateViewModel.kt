package com.silokusuma.swivly.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.silokusuma.swivly.data.repository.ApiResult
import com.silokusuma.swivly.data.repository.UpdateRepository
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UpdateUiState(
    val baseVersion: String = BuildConfig.VERSION_NAME,
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val latestVersion: String? = null,
    val targetBaseVersion: String = BuildConfig.VERSION_NAME,
    val updateAvailable: Boolean = false,
    val isDismissed: Boolean = false,
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val forceUpdate: Boolean = false,
    val title: String = "",
    val releaseNotes: String = "",
    val packageUrl: String = "",
    val packageSizeBytes: Long = 0L
)

class UpdateViewModel(
    private val updateRepository: UpdateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UpdateUiState())
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val effective = updateRepository.syncStoredUiPatch()
            _uiState.update { it.copy(currentVersion = effective) }
        }
    }

    fun checkForUpdate(userInitiated: Boolean = false) {
        if (_uiState.value.isChecking || _uiState.value.isDownloading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isChecking = true) }
            when (val res = updateRepository.checkForUpdate()) {
                is ApiResult.Success -> {
                    val info = res.data
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            baseVersion = info.baseVersion,
                            currentVersion = info.currentVersion,
                            latestVersion = info.latestVersion,
                            targetBaseVersion = info.targetBaseVersion,
                            updateAvailable = info.updateAvailable,
                            isDismissed = if (userInitiated) false else it.isDismissed,
                            forceUpdate = info.forceUpdate,
                            title = info.title,
                            releaseNotes = info.releaseNotes,
                            packageUrl = info.packageUrl,
                            packageSizeBytes = info.packageSizeBytes
                        )
                    }
                    if (userInitiated && !info.updateAvailable) {
                        SwivlyToastManager.showSuccess("Aplikasi sudah versi terbaru (v${info.currentVersion}).")
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isChecking = false) }
                    if (userInitiated) {
                        SwivlyToastManager.showError(res.message)
                    }
                }
            }
        }
    }

    fun applyAvailableUpdate() {
        val state = _uiState.value
        if (state.isDownloading || state.packageUrl.isBlank()) return
        val fallbackVersion = state.latestVersion ?: state.currentVersion

        viewModelScope.launch {
            _uiState.update { it.copy(isDownloading = true) }
            when (val res = updateRepository.downloadAndApplyPackage(state.packageUrl, fallbackVersion)) {
                is ApiResult.Success -> {
                    val appliedVersion = res.data.version.ifBlank { fallbackVersion }
                    _uiState.update {
                        it.copy(
                            isDownloading = false,
                            currentVersion = appliedVersion,
                            latestVersion = appliedVersion,
                            updateAvailable = false,
                            isDismissed = true
                        )
                    }
                    SwivlyToastManager.showSuccess("Update ringan ke v$appliedVersion berhasil diterapkan!")
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isDownloading = false) }
                    SwivlyToastManager.showError(res.message)
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        if (!_uiState.value.forceUpdate && !_uiState.value.isDownloading) {
            _uiState.update { it.copy(isDismissed = true) }
        }
    }
}
