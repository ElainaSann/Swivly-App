package com.silokusuma.swivly.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.silokusuma.swivly.data.remote.GoalDto
import com.silokusuma.swivly.data.remote.GoalProgressDto
import com.silokusuma.swivly.data.remote.GoalRequest
import com.silokusuma.swivly.data.remote.JournalDto
import com.silokusuma.swivly.data.repository.ApiResult
import com.silokusuma.swivly.data.repository.LearningRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GoalDetailUiState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val actionMessage: String? = null,
    val goal: GoalDto? = null,
    val progressHistory: List<GoalProgressDto> = emptyList(),
    val linkedJournals: List<JournalDto> = emptyList(),
    val deleted: Boolean = false
)

data class GoalFormUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isUploadingCover: Boolean = false,
    val uploadedCoverUrl: String? = null,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val savedGoal: GoalDto? = null,
    val initialGoal: GoalDto? = null
)

class GoalViewModel(
    private val learningRepository: LearningRepository
) : ViewModel() {

    private val _detailState = MutableStateFlow(GoalDetailUiState())
    val detailState: StateFlow<GoalDetailUiState> = _detailState.asStateFlow()

    private val _formState = MutableStateFlow(GoalFormUiState())
    val formState: StateFlow<GoalFormUiState> = _formState.asStateFlow()

    fun loadGoalDetail(goalId: Long) {
        viewModelScope.launch {
            _detailState.update { it.copy(isLoading = true, errorMessage = null, deleted = false, actionMessage = null) }
            when (val res = learningRepository.getGoalDetail(goalId)) {
                is ApiResult.Success -> {
                    _detailState.update {
                        it.copy(
                            isLoading = false,
                            goal = res.data.goal,
                            progressHistory = res.data.progressHistory,
                            linkedJournals = res.data.journals
                        )
                    }
                }
                is ApiResult.Error -> {
                    _detailState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun updateProgress(goalId: Long, newValue: Double, note: String) {
        viewModelScope.launch {
            _detailState.update { it.copy(isSubmitting = true, actionMessage = null, errorMessage = null) }
            when (val res = learningRepository.updateGoalProgress(goalId, currentProgress = newValue, delta = null, note = note)) {
                is ApiResult.Success -> {
                    _detailState.update {
                        it.copy(
                            isSubmitting = false,
                            goal = res.data.goal,
                            progressHistory = res.data.history,
                            actionMessage = res.message
                        )
                    }
                }
                is ApiResult.Error -> {
                    _detailState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun updateStatus(goalId: Long, status: String) {
        viewModelScope.launch {
            _detailState.update { it.copy(isSubmitting = true, actionMessage = null, errorMessage = null) }
            when (val res = learningRepository.updateGoalStatus(goalId, status)) {
                is ApiResult.Success -> {
                    _detailState.update {
                        it.copy(
                            isSubmitting = false,
                            goal = res.data,
                            actionMessage = res.message
                        )
                    }
                }
                is ApiResult.Error -> {
                    _detailState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun deleteGoal(goalId: Long) {
        viewModelScope.launch {
            _detailState.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (val res = learningRepository.deleteGoal(goalId)) {
                is ApiResult.Success -> _detailState.update { it.copy(isSubmitting = false, deleted = true) }
                is ApiResult.Error -> _detailState.update { it.copy(isSubmitting = false, errorMessage = res.message) }
            }
        }
    }

    fun initFormForCreate() {
        _formState.value = GoalFormUiState()
    }

    fun loadGoalForEdit(goalId: Long) {
        viewModelScope.launch {
            _formState.value = GoalFormUiState(isLoading = true)
            when (val res = learningRepository.getGoalDetail(goalId)) {
                is ApiResult.Success -> {
                    _formState.value = GoalFormUiState(
                        isLoading = false,
                        initialGoal = res.data.goal,
                        uploadedCoverUrl = res.data.goal.coverUrl
                    )
                }
                is ApiResult.Error -> {
                    _formState.value = GoalFormUiState(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }

    fun uploadCover(uri: Uri) {
        viewModelScope.launch {
            _formState.update { it.copy(isUploadingCover = true, errorMessage = null) }
            when (val res = learningRepository.uploadImageUri(uri)) {
                is ApiResult.Success -> _formState.update { it.copy(isUploadingCover = false, uploadedCoverUrl = res.data.url) }
                is ApiResult.Error -> _formState.update { it.copy(isUploadingCover = false, errorMessage = res.message) }
            }
        }
    }

    fun saveGoal(
        editingGoalId: Long?,
        title: String,
        description: String,
        category: String,
        targetDate: String?,
        priority: String,
        targetProgressText: String,
        currentProgressText: String,
        unit: String,
        visibility: String,
        groupId: Long?
    ) {
        val target = targetProgressText.toDoubleOrNull()
        val current = currentProgressText.toDoubleOrNull() ?: 0.0
        val errs = mutableMapOf<String, String>()
        if (title.trim().length < 3) errs["title"] = "Judul target minimal 3 karakter."
        if (target == null || target <= 0.0) errs["target_progress"] = "Target progress harus lebih dari 0."
        if (current < 0.0) errs["current_progress"] = "Progress tidak boleh negatif."

        if (errs.isNotEmpty()) {
            _formState.update { it.copy(fieldErrors = errs) }
            return
        }

        val req = GoalRequest(
            title = title.trim(),
            description = description.trim(),
            category = category.trim().ifBlank { "General" },
            targetDate = targetDate?.trim()?.takeIf { it.isNotBlank() },
            priority = priority,
            targetProgress = target ?: 100.0,
            currentProgress = current.coerceAtMost(target ?: 100.0),
            unit = unit.trim().ifBlank { "%" },
            visibility = visibility,
            coverUrl = _formState.value.uploadedCoverUrl,
            groupId = groupId
        )

        viewModelScope.launch {
            _formState.update { it.copy(isSaving = true, errorMessage = null, fieldErrors = emptyMap()) }
            val res = if (editingGoalId == null) {
                learningRepository.createGoal(req)
            } else {
                learningRepository.updateGoal(editingGoalId, req)
            }
            when (res) {
                is ApiResult.Success -> _formState.update { it.copy(isSaving = false, savedGoal = res.data) }
                is ApiResult.Error -> _formState.update { it.copy(isSaving = false, errorMessage = res.message, fieldErrors = res.fieldErrors) }
            }
        }
    }
}
