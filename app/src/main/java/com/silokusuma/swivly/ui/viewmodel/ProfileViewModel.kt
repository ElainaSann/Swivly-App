package com.silokusuma.swivly.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.silokusuma.swivly.data.local.SessionManager
import com.silokusuma.swivly.data.remote.GoalDto
import com.silokusuma.swivly.data.remote.JournalDto
import com.silokusuma.swivly.data.remote.UpdateProfileRequest
import com.silokusuma.swivly.data.remote.UserDto
import com.silokusuma.swivly.data.repository.ApiResult
import com.silokusuma.swivly.data.repository.AuthRepository
import com.silokusuma.swivly.data.repository.CommunityRepository
import com.silokusuma.swivly.data.repository.LearningRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val user: UserDto? = null,
    val goals: List<GoalDto> = emptyList(),
    val journals: List<JournalDto> = emptyList(),
    val isOwnProfile: Boolean = true
)

data class EditProfileUiState(
    val isSaving: Boolean = false,
    val isUploadingAvatar: Boolean = false,
    val uploadedAvatarUrl: String? = null,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val saved: Boolean = false
)

data class SettingsUiState(
    val isPrivateAccount: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val isUpdatingPrivacy: Boolean = false,
    val message: String? = null
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val communityRepository: CommunityRepository,
    private val learningRepository: LearningRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _profileState = MutableStateFlow(ProfileUiState())
    val profileState: StateFlow<ProfileUiState> = _profileState.asStateFlow()

    private val _editState = MutableStateFlow(EditProfileUiState())
    val editState: StateFlow<EditProfileUiState> = _editState.asStateFlow()

    private val _settingsState = MutableStateFlow(SettingsUiState())
    val settingsState: StateFlow<SettingsUiState> = _settingsState.asStateFlow()

    fun loadProfile(targetUserId: Long? = null) {
        viewModelScope.launch {
            _profileState.update { it.copy(isLoading = true, errorMessage = null) }
            val myId = sessionManager.userIdFlow.first()
            val resolvedId = targetUserId ?: myId

            if (resolvedId == 0L) {
                when (val meRes = authRepository.fetchMe()) {
                    is ApiResult.Success -> loadUserDetail(meRes.data.id, meRes.data.id)
                    is ApiResult.Error -> _profileState.update { it.copy(isLoading = false, errorMessage = meRes.message) }
                }
            } else {
                loadUserDetail(resolvedId, myId)
            }
        }
    }

    private suspend fun loadUserDetail(targetId: Long, myId: Long) {
        when (val res = communityRepository.getUserProfile(targetId)) {
            is ApiResult.Success -> {
                val user = res.data.user
                _profileState.update {
                    it.copy(
                        isLoading = false,
                        user = user,
                        goals = res.data.goals,
                        journals = res.data.journals,
                        isOwnProfile = (targetId == myId || myId == 0L)
                    )
                }
                if (targetId == myId) {
                    _settingsState.update { it.copy(isPrivateAccount = user.isPrivate) }
                }
            }
            is ApiResult.Error -> _profileState.update { it.copy(isLoading = false, errorMessage = res.message) }
        }
    }

    fun toggleFollow(userId: Long, currentlyFollowing: Boolean) {
        viewModelScope.launch {
            when (communityRepository.toggleFollow(userId, currentlyFollowing)) {
                is ApiResult.Success -> loadProfile(userId)
                is ApiResult.Error -> Unit
            }
        }
    }

    fun initEditProfile() {
        val current = _profileState.value.user
        _editState.value = EditProfileUiState(uploadedAvatarUrl = current?.avatarUrl)
        if (current == null) {
            loadProfile(null)
        }
    }

    fun uploadAvatar(uri: Uri) {
        viewModelScope.launch {
            _editState.update { it.copy(isUploadingAvatar = true, errorMessage = null) }
            when (val res = learningRepository.uploadImageUri(uri)) {
                is ApiResult.Success -> _editState.update { it.copy(isUploadingAvatar = false, uploadedAvatarUrl = res.data.url) }
                is ApiResult.Error -> _editState.update { it.copy(isUploadingAvatar = false, errorMessage = res.message) }
            }
        }
    }

    fun saveProfile(name: String, username: String, bio: String, isPrivate: Boolean) {
        val errs = mutableMapOf<String, String>()
        if (name.trim().length < 2) errs["name"] = "Nama minimal 2 karakter."
        if (!username.trim().matches(Regex("^[a-zA-Z0-9_]{3,24}$"))) {
            errs["username"] = "Username harus 3-24 karakter (huruf, angka, underscore)."
        }
        if (errs.isNotEmpty()) {
            _editState.update { it.copy(fieldErrors = errs) }
            return
        }

        viewModelScope.launch {
            _editState.update { it.copy(isSaving = true, errorMessage = null, fieldErrors = emptyMap()) }
            val req = UpdateProfileRequest(
                name = name.trim(),
                username = username.trim().lowercase(),
                bio = bio.trim(),
                avatarUrl = _editState.value.uploadedAvatarUrl,
                isPrivate = isPrivate
            )
            when (val res = communityRepository.updateMyProfile(req)) {
                is ApiResult.Success -> {
                    _profileState.update { it.copy(user = res.data) }
                    _editState.update { it.copy(isSaving = false, saved = true) }
                }
                is ApiResult.Error -> {
                    _editState.update { it.copy(isSaving = false, errorMessage = res.message, fieldErrors = res.fieldErrors) }
                }
            }
        }
    }

    fun loadSettings() {
        viewModelScope.launch {
            val notifEnabled = sessionManager.notificationsEnabledFlow.first()
            val user = _profileState.value.user ?: (authRepository.fetchMe() as? ApiResult.Success)?.data
            _settingsState.update {
                it.copy(
                    notificationsEnabled = notifEnabled,
                    isPrivateAccount = user?.isPrivate ?: false,
                    message = null
                )
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            sessionManager.setNotificationsEnabled(enabled)
            _settingsState.update { it.copy(notificationsEnabled = enabled) }
        }
    }

    fun togglePrivacy(isPrivate: Boolean) {
        val user = _profileState.value.user ?: return
        viewModelScope.launch {
            _settingsState.update { it.copy(isUpdatingPrivacy = true, message = null) }
            val req = UpdateProfileRequest(
                name = user.name,
                username = user.username,
                bio = user.bio,
                avatarUrl = user.avatarUrl,
                isPrivate = isPrivate
            )
            when (val res = communityRepository.updateMyProfile(req)) {
                is ApiResult.Success -> {
                    _profileState.update { it.copy(user = res.data) }
                    _settingsState.update {
                        it.copy(isUpdatingPrivacy = false, isPrivateAccount = res.data.isPrivate, message = "Pengaturan privasi diperbarui.")
                    }
                }
                is ApiResult.Error -> _settingsState.update { it.copy(isUpdatingPrivacy = false, message = res.message) }
            }
        }
    }
}
