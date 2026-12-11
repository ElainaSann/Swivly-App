package com.silokusuma.swivly.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.silokusuma.swivly.data.remote.ExploreResponseDto
import com.silokusuma.swivly.data.remote.UserDto
import com.silokusuma.swivly.data.repository.ApiResult
import com.silokusuma.swivly.data.repository.CommunityRepository
import com.silokusuma.swivly.data.repository.LearningRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExploreUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val query: String = "",
    val selectedCategory: String = "",
    val selectedType: String = "all",
    val data: ExploreResponseDto = ExploreResponseDto()
)

class ExploreViewModel(
    private val learningRepository: LearningRepository,
    private val communityRepository: CommunityRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    init {
        search()
    }

    fun updateQuery(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = if (it.selectedCategory == category) "" else category) }
        search()
    }

    fun selectType(type: String) {
        _uiState.update { it.copy(selectedType = type) }
        search()
    }

    fun search() {
        val cur = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = learningRepository.explore(cur.query, cur.selectedCategory, cur.selectedType)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, data = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = res.message) }
            }
        }
    }

    fun toggleFollow(user: UserDto) {
        val wasFollowing = user.isFollowing
        _uiState.update { state ->
            state.copy(
                data = state.data.copy(
                    users = state.data.users.map {
                        if (it.id == user.id) {
                            it.copy(
                                isFollowing = !wasFollowing,
                                followersCount = (it.followersCount + if (wasFollowing) -1 else 1).coerceAtLeast(0)
                            )
                        } else it
                    }
                )
            )
        }
        viewModelScope.launch {
            if (communityRepository.toggleFollow(user.id, wasFollowing) is ApiResult.Error) {
                _uiState.update { state ->
                    state.copy(
                        data = state.data.copy(
                            users = state.data.users.map { if (it.id == user.id) user else it }
                        )
                    )
                }
            }
        }
    }
}
