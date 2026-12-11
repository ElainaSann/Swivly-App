package com.silokusuma.swivly.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.silokusuma.swivly.data.remote.CommentDto
import com.silokusuma.swivly.data.remote.CreateJournalRequest
import com.silokusuma.swivly.data.remote.GoalDto
import com.silokusuma.swivly.data.remote.JournalDto
import com.silokusuma.swivly.data.repository.ApiResult
import com.silokusuma.swivly.data.repository.LearningRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JournalScreenUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val journals: List<JournalDto> = emptyList(),
    val selectedJournal: JournalDto? = null,
    val comments: List<CommentDto> = emptyList(),
    val isLoadingComments: Boolean = false,
    val isPostingComment: Boolean = false,
    val bookmarkedOnly: Boolean = false
)

data class CreateJournalUiState(
    val isLoadingGoals: Boolean = false,
    val isSaving: Boolean = false,
    val isUploadingPhoto: Boolean = false,
    val uploadedPhotoUrl: String? = null,
    val availableGoals: List<GoalDto> = emptyList(),
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val createdJournal: JournalDto? = null
)

class JournalViewModel(
    private val learningRepository: LearningRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(JournalScreenUiState())
    val uiState: StateFlow<JournalScreenUiState> = _uiState.asStateFlow()

    private val _createState = MutableStateFlow(CreateJournalUiState())
    val createState: StateFlow<CreateJournalUiState> = _createState.asStateFlow()

    fun loadJournals(journalId: Long? = null, goalId: Long? = null, bookmarkedOnly: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, bookmarkedOnly = bookmarkedOnly) }
            when (val res = learningRepository.getJournals(goalId = goalId, bookmarked = bookmarkedOnly)) {
                is ApiResult.Success -> {
                    val items = res.data.items
                    val target = if (journalId != null) items.find { it.id == journalId } else null
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            journals = items,
                            selectedJournal = target ?: it.selectedJournal
                        )
                    }
                    if (target != null) {
                        loadComments(target.id)
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun selectJournalForComments(journal: JournalDto) {
        _uiState.update { it.copy(selectedJournal = journal, comments = emptyList()) }
        loadComments(journal.id)
    }

    fun clearSelectedJournal() {
        _uiState.update { it.copy(selectedJournal = null, comments = emptyList()) }
    }

    private fun loadComments(journalId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingComments = true) }
            when (val res = learningRepository.getComments(journalId)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoadingComments = false, comments = res.data.items) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoadingComments = false) }
            }
        }
    }

    fun postComment(journalId: Long, body: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPostingComment = true) }
            when (val res = learningRepository.addComment(journalId, body.trim())) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isPostingComment = false,
                            comments = state.comments + res.data,
                            journals = state.journals.map { j ->
                                if (j.id == journalId) j.copy(commentsCount = j.commentsCount + 1) else j
                            },
                            selectedJournal = state.selectedJournal?.let { sel ->
                                if (sel.id == journalId) sel.copy(commentsCount = sel.commentsCount + 1) else sel
                            }
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(isPostingComment = false, errorMessage = res.message) }
            }
        }
    }

    fun toggleLike(journal: JournalDto) {
        viewModelScope.launch {
            when (val res = learningRepository.toggleLike(journal.id, journal.isLiked)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            journals = state.journals.map { if (it.id == journal.id) res.data else it },
                            selectedJournal = if (state.selectedJournal?.id == journal.id) res.data else state.selectedJournal
                        )
                    }
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun toggleBookmark(journal: JournalDto) {
        viewModelScope.launch {
            when (val res = learningRepository.toggleBookmark(journal.id, journal.isBookmarked)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            journals = state.journals.map { if (it.id == journal.id) res.data else it },
                            selectedJournal = if (state.selectedJournal?.id == journal.id) res.data else state.selectedJournal
                        )
                    }
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun deleteJournal(journalId: Long) {
        viewModelScope.launch {
            when (val res = learningRepository.deleteJournal(journalId)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            journals = state.journals.filterNot { it.id == journalId },
                            selectedJournal = if (state.selectedJournal?.id == journalId) null else state.selectedJournal
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun initCreateJournal() {
        _createState.value = CreateJournalUiState(isLoadingGoals = true)
        viewModelScope.launch {
            when (val res = learningRepository.getGoals(status = "active")) {
                is ApiResult.Success -> _createState.update { it.copy(isLoadingGoals = false, availableGoals = res.data.items) }
                is ApiResult.Error -> _createState.update { it.copy(isLoadingGoals = false) }
            }
        }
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

    fun submitJournal(
        goalId: Long?,
        groupId: Long?,
        whatLearned: String,
        understood: String,
        difficulties: String,
        durationMinutesText: String,
        progressIncrementText: String,
        attachmentUrl: String,
        visibility: String
    ) {
        val errs = mutableMapOf<String, String>()
        if (whatLearned.trim().length < 3) errs["what_learned"] = "Jelaskan apa yang dipelajari (min. 3 karakter)."
        val duration = durationMinutesText.toIntOrNull() ?: -1
        if (duration < 0) errs["duration_minutes"] = "Durasi belajar harus angka >= 0."

        if (errs.isNotEmpty()) {
            _createState.update { it.copy(fieldErrors = errs) }
            return
        }

        val req = CreateJournalRequest(
            goalId = goalId,
            groupId = groupId,
            whatLearned = whatLearned.trim(),
            understood = understood.trim(),
            difficulties = difficulties.trim(),
            durationMinutes = duration,
            photoUrl = _createState.value.uploadedPhotoUrl,
            attachmentUrl = attachmentUrl.trim().takeIf { it.isNotBlank() },
            visibility = visibility,
            progressIncrement = progressIncrementText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        )

        viewModelScope.launch {
            _createState.update { it.copy(isSaving = true, errorMessage = null, fieldErrors = emptyMap()) }
            when (val res = learningRepository.createJournal(req)) {
                is ApiResult.Success -> _createState.update { it.copy(isSaving = false, createdJournal = res.data) }
                is ApiResult.Error -> _createState.update { it.copy(isSaving = false, errorMessage = res.message, fieldErrors = res.fieldErrors) }
            }
        }
    }
}
