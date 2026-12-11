package com.silokusuma.swivly.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.silokusuma.swivly.data.remote.ChallengeDto
import com.silokusuma.swivly.data.remote.ChallengeUpdateLogDto
import com.silokusuma.swivly.data.remote.CreateChallengeRequest
import com.silokusuma.swivly.data.remote.GroupDto
import com.silokusuma.swivly.data.remote.LeaderboardEntryDto
import com.silokusuma.swivly.data.repository.ApiResult
import com.silokusuma.swivly.data.repository.CommunityRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChallengeListUiState(
    val isLoading: Boolean = true,
    val isCreating: Boolean = false,
    val errorMessage: String? = null,
    val challenges: List<ChallengeDto> = emptyList(),
    val manageableGroups: List<GroupDto> = emptyList(),
    val createdChallenge: ChallengeDto? = null
)

data class ChallengeDetailUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val actionMessage: String? = null,
    val challenge: ChallengeDto? = null,
    val leaderboard: List<LeaderboardEntryDto> = emptyList(),
    val recentUpdates: List<ChallengeUpdateLogDto> = emptyList()
)

class ChallengeViewModel(
    private val communityRepository: CommunityRepository
) : ViewModel() {

    private val _listState = MutableStateFlow(ChallengeListUiState())
    val listState: StateFlow<ChallengeListUiState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow(ChallengeDetailUiState())
    val detailState: StateFlow<ChallengeDetailUiState> = _detailState.asStateFlow()

    fun loadChallenges(groupId: Long? = null) {
        viewModelScope.launch {
            _listState.update { it.copy(isLoading = true, errorMessage = null, createdChallenge = null) }
            val chDef = async { communityRepository.getChallenges(groupId = groupId) }
            val grDef = async { communityRepository.getGroups(filter = "joined") }

            val chRes = chDef.await()
            val grRes = grDef.await()

            val adminGroups = (grRes as? ApiResult.Success)?.data?.items
                ?.filter { it.myRole == "owner" || it.myRole == "admin" }
                ?: emptyList()

            when (chRes) {
                is ApiResult.Success -> {
                    _listState.update {
                        it.copy(
                            isLoading = false,
                            challenges = chRes.data.items,
                            manageableGroups = adminGroups
                        )
                    }
                }
                is ApiResult.Error -> _listState.update { it.copy(isLoading = false, errorMessage = chRes.message) }
            }
        }
    }

    fun createChallenge(
        groupId: Long,
        title: String,
        description: String,
        durationDays: Int,
        targetValue: Double,
        unit: String
    ) {
        if (title.trim().length < 3 || durationDays <= 0 || targetValue <= 0) {
            _listState.update { it.copy(errorMessage = "Lengkapi judul, durasi, dan target tantangan dengan benar.") }
            return
        }
        viewModelScope.launch {
            _listState.update { it.copy(isCreating = true, errorMessage = null) }
            val req = CreateChallengeRequest(
                groupId = groupId,
                title = title.trim(),
                description = description.trim(),
                durationDays = durationDays,
                targetValue = targetValue,
                unit = unit.trim().ifBlank { "sesi" }
            )
            when (val res = communityRepository.createChallenge(req)) {
                is ApiResult.Success -> {
                    _listState.update { it.copy(isCreating = false, createdChallenge = res.data) }
                    loadChallenges()
                }
                is ApiResult.Error -> _listState.update { it.copy(isCreating = false, errorMessage = res.message) }
            }
        }
    }

    fun loadChallengeDetail(challengeId: Long) {
        viewModelScope.launch {
            _detailState.update { it.copy(isLoading = true, errorMessage = null, actionMessage = null) }
            val detDef = async { communityRepository.getChallengeDetail(challengeId) }
            val lbDef = async { communityRepository.getChallengeLeaderboard(challengeId) }

            val detRes = detDef.await()
            val lbRes = lbDef.await()

            when (detRes) {
                is ApiResult.Success -> {
                    _detailState.update {
                        it.copy(
                            isLoading = false,
                            challenge = detRes.data.challenge,
                            recentUpdates = detRes.data.recentUpdates,
                            leaderboard = (lbRes as? ApiResult.Success)?.data?.items ?: emptyList()
                        )
                    }
                }
                is ApiResult.Error -> _detailState.update { it.copy(isLoading = false, errorMessage = detRes.message) }
            }
        }
    }

    fun joinChallenge(challengeId: Long) {
        viewModelScope.launch {
            _detailState.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (val res = communityRepository.joinChallenge(challengeId)) {
                is ApiResult.Success -> {
                    _detailState.update { it.copy(isSubmitting = false, actionMessage = res.message) }
                    loadChallengeDetail(challengeId)
                }
                is ApiResult.Error -> _detailState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
            }
        }
    }

    fun submitProgress(challengeId: Long, delta: Double, note: String) {
        if (delta <= 0) {
            _detailState.update { it.copy(errorMessage = "Nilai progress harus lebih besar dari 0.") }
            return
        }
        viewModelScope.launch {
            _detailState.update { it.copy(isSubmitting = true, errorMessage = null, actionMessage = null) }
            when (val res = communityRepository.submitChallengeProgress(challengeId, delta, note)) {
                is ApiResult.Success -> {
                    _detailState.update { it.copy(isSubmitting = false, actionMessage = res.message) }
                    loadChallengeDetail(challengeId)
                }
                is ApiResult.Error -> _detailState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
            }
        }
    }
}
