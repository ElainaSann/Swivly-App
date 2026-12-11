package com.silokusuma.swivly.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.silokusuma.swivly.data.remote.ChallengeDto
import com.silokusuma.swivly.data.remote.CreateGroupRequest
import com.silokusuma.swivly.data.remote.GoalDto
import com.silokusuma.swivly.data.remote.GroupDto
import com.silokusuma.swivly.data.remote.GroupMemberDto
import com.silokusuma.swivly.data.repository.ApiResult
import com.silokusuma.swivly.data.repository.CommunityRepository
import com.silokusuma.swivly.data.repository.LearningRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GroupListUiState(
    val isLoading: Boolean = true,
    val isJoiningByCode: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val filter: String = "all",
    val groups: List<GroupDto> = emptyList()
)

data class GroupDetailUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val actionMessage: String? = null,
    val group: GroupDto? = null,
    val goals: List<GoalDto> = emptyList(),
    val challenges: List<ChallengeDto> = emptyList(),
    val members: List<GroupMemberDto> = emptyList(),
    val leftGroup: Boolean = false
)

data class CreateGroupUiState(
    val isSaving: Boolean = false,
    val isUploadingPhoto: Boolean = false,
    val uploadedPhotoUrl: String? = null,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val createdGroup: GroupDto? = null
)

class GroupViewModel(
    private val communityRepository: CommunityRepository,
    private val learningRepository: LearningRepository
) : ViewModel() {

    private val _listState = MutableStateFlow(GroupListUiState())
    val listState: StateFlow<GroupListUiState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow(GroupDetailUiState())
    val detailState: StateFlow<GroupDetailUiState> = _detailState.asStateFlow()

    private val _createState = MutableStateFlow(CreateGroupUiState())
    val createState: StateFlow<CreateGroupUiState> = _createState.asStateFlow()

    init {
        loadGroups()
    }

    fun loadGroups(filter: String = _listState.value.filter, query: String = "") {
        viewModelScope.launch {
            _listState.update { it.copy(isLoading = true, filter = filter, errorMessage = null) }
            when (val res = communityRepository.getGroups(filter = filter, query = query)) {
                is ApiResult.Success -> _listState.update { it.copy(isLoading = false, groups = res.data.items) }
                is ApiResult.Error -> _listState.update { it.copy(isLoading = false, errorMessage = res.message) }
            }
        }
    }

    fun joinByCode(code: String) {
        if (code.isBlank()) return
        viewModelScope.launch {
            _listState.update { it.copy(isJoiningByCode = true, errorMessage = null, infoMessage = null) }
            when (val res = communityRepository.joinGroupByCode(code)) {
                is ApiResult.Success -> {
                    _listState.update { it.copy(isJoiningByCode = false, infoMessage = "Berhasil bergabung ke ${res.data.name}") }
                    loadGroups()
                }
                is ApiResult.Error -> _listState.update { it.copy(isJoiningByCode = false, errorMessage = res.message) }
            }
        }
    }

    fun loadGroupDetail(groupId: Long) {
        viewModelScope.launch {
            _detailState.update { it.copy(isLoading = true, errorMessage = null, actionMessage = null, leftGroup = false) }
            val detailDef = async { communityRepository.getGroupDetail(groupId) }
            val membersDef = async { communityRepository.getGroupMembers(groupId) }

            val detailRes = detailDef.await()
            val membersRes = membersDef.await()

            when (detailRes) {
                is ApiResult.Success -> {
                    _detailState.update {
                        it.copy(
                            isLoading = false,
                            group = detailRes.data.group,
                            goals = detailRes.data.goals,
                            challenges = detailRes.data.challenges,
                            members = (membersRes as? ApiResult.Success)?.data?.items ?: emptyList()
                        )
                    }
                }
                is ApiResult.Error -> _detailState.update { it.copy(isLoading = false, errorMessage = detailRes.message) }
            }
        }
    }

    fun joinGroup(groupId: Long, inviteCode: String = "") {
        viewModelScope.launch {
            _detailState.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (val res = communityRepository.joinGroup(groupId, inviteCode)) {
                is ApiResult.Success -> {
                    _detailState.update { it.copy(isSubmitting = false, actionMessage = res.message) }
                    loadGroupDetail(groupId)
                }
                is ApiResult.Error -> _detailState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
            }
        }
    }

    fun inviteMember(groupId: Long, username: String) {
        if (username.isBlank()) return
        viewModelScope.launch {
            _detailState.update { it.copy(isSubmitting = true, errorMessage = null, actionMessage = null) }
            when (val res = communityRepository.inviteMember(groupId, username)) {
                is ApiResult.Success -> _detailState.update { it.copy(isSubmitting = false, actionMessage = res.message) }
                is ApiResult.Error -> _detailState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
            }
        }
    }

    fun leaveGroup(groupId: Long) {
        viewModelScope.launch {
            _detailState.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (val res = communityRepository.leaveGroup(groupId)) {
                is ApiResult.Success -> _detailState.update { it.copy(isSubmitting = false, leftGroup = true) }
                is ApiResult.Error -> _detailState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
            }
        }
    }

    fun initCreateGroup() {
        _createState.value = CreateGroupUiState()
    }

    fun uploadPhoto(uri: Uri) {
        viewModelScope.launch {
            _createState.update { it.copy(isUploadingPhoto = true, errorMessage = null) }
            when (val res = learningRepository.uploadImageUri(uri)) {
                is ApiResult.Success -> _createState.update { it.copy(isUploadingPhoto = false, uploadedPhotoUrl = res.data.url) }
                is ApiResult.Error -> _createState.update { it.copy(isUploadingPhoto = false, errorMessage = res.message) }
            }
        }
    }

    fun createGroup(name: String, description: String, category: String, targetSummary: String, isPublic: Boolean) {
        if (name.trim().length < 3) {
            _createState.update { it.copy(fieldErrors = mapOf("name" to "Nama kelompok minimal 3 karakter.")) }
            return
        }
        viewModelScope.launch {
            _createState.update { it.copy(isSaving = true, errorMessage = null, fieldErrors = emptyMap()) }
            val req = CreateGroupRequest(
                name = name.trim(),
                description = description.trim(),
                category = category.trim().ifBlank { "General" },
                targetSummary = targetSummary.trim(),
                photoUrl = _createState.value.uploadedPhotoUrl,
                isPublic = isPublic
            )
            when (val res = communityRepository.createGroup(req)) {
                is ApiResult.Success -> _createState.update { it.copy(isSaving = false, createdGroup = res.data) }
                is ApiResult.Error -> _createState.update { it.copy(isSaving = false, errorMessage = res.message, fieldErrors = res.fieldErrors) }
            }
        }
    }
}
