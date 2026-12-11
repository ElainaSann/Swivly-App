package com.silokusuma.swivly.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.silokusuma.swivly.data.remote.ChallengeDto
import com.silokusuma.swivly.data.remote.DashboardSummaryDto
import com.silokusuma.swivly.data.remote.FeedItemDto
import com.silokusuma.swivly.data.remote.GoalDto
import com.silokusuma.swivly.data.remote.UserDto
import com.silokusuma.swivly.data.repository.ApiResult
import com.silokusuma.swivly.data.repository.AuthRepository
import com.silokusuma.swivly.data.repository.CommunityRepository
import com.silokusuma.swivly.data.repository.LearningRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val user: UserDto? = null,
    val summary: DashboardSummaryDto = DashboardSummaryDto(),
    val activeGoals: List<GoalDto> = emptyList(),
    val ongoingChallenges: List<ChallengeDto> = emptyList(),
    val feedItems: List<FeedItemDto> = emptyList(),
    val currentPage: Int = 1,
    val canLoadMore: Boolean = false
)

class HomeViewModel(
    private val authRepository: AuthRepository,
    private val learningRepository: LearningRepository,
    private val communityRepository: CommunityRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
    }

    fun loadDashboard(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isRefresh && it.feedItems.isEmpty() && it.activeGoals.isEmpty(),
                    isRefreshing = isRefresh,
                    errorMessage = null
                )
            }

            val meDeferred = async { authRepository.fetchMe() }
            val feedDeferred = async { learningRepository.getFeed(page = 1) }
            val goalsDeferred = async { learningRepository.getGoals(status = "active", page = 1) }
            val challengesDeferred = async { communityRepository.getChallenges(status = "active") }

            val meRes = meDeferred.await()
            val feedRes = feedDeferred.await()
            val goalsRes = goalsDeferred.await()
            val challengesRes = challengesDeferred.await()

            val firstError = listOf(feedRes, goalsRes).filterIsInstance<ApiResult.Error>().firstOrNull()

            _uiState.update { state ->
                val feedData = (feedRes as? ApiResult.Success)?.data
                state.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = if (feedData == null) firstError?.message else null,
                    user = (meRes as? ApiResult.Success)?.data ?: state.user,
                    summary = feedData?.summary ?: state.summary,
                    activeGoals = (goalsRes as? ApiResult.Success)?.data?.items ?: state.activeGoals,
                    ongoingChallenges = (challengesRes as? ApiResult.Success)?.data?.items?.take(5) ?: state.ongoingChallenges,
                    feedItems = feedData?.items ?: state.feedItems,
                    currentPage = 1,
                    canLoadMore = (feedData?.items?.size ?: 0) >= 20
                )
            }
        }
    }

    fun loadMoreFeed() {
        val state = _uiState.value
        if (!state.canLoadMore || state.isLoading || state.isLoadingMore) return
        val nextPage = state.currentPage + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, errorMessage = null) }
            when (val res = learningRepository.getFeed(page = nextPage)) {
                is ApiResult.Success -> {
                    _uiState.update { cur ->
                        cur.copy(
                            isLoadingMore = false,
                            feedItems = cur.feedItems + res.data.items,
                            currentPage = nextPage,
                            canLoadMore = res.data.items.size >= 20
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoadingMore = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun toggleFeedLike(item: FeedItemDto) {
        if (item.itemType != "journal") return
        val wasLiked = item.isLiked
        // Optimistic update
        _uiState.update { state ->
            state.copy(
                feedItems = state.feedItems.map {
                    if (it.itemType == "journal" && it.entityId == item.entityId) {
                        it.copy(
                            isLiked = !wasLiked,
                            likesCount = (it.likesCount + if (wasLiked) -1 else 1).coerceAtLeast(0)
                        )
                    } else it
                }
            )
        }
        viewModelScope.launch {
            when (val res = learningRepository.toggleLike(item.entityId, wasLiked)) {
                is ApiResult.Success -> {
                    val updated = res.data
                    _uiState.update { state ->
                        state.copy(
                            feedItems = state.feedItems.map {
                                if (it.itemType == "journal" && it.entityId == item.entityId) {
                                    it.copy(isLiked = updated.isLiked, likesCount = updated.likesCount)
                                } else it
                            }
                        )
                    }
                }
                is ApiResult.Error -> {
                    // Revert on error
                    _uiState.update { state ->
                        state.copy(
                            feedItems = state.feedItems.map {
                                if (it.itemType == "journal" && it.entityId == item.entityId) item else it
                            }
                        )
                    }
                }
            }
        }
    }

    fun toggleFeedBookmark(item: FeedItemDto) {
        if (item.itemType != "journal") return
        val wasBookmarked = item.isBookmarked
        _uiState.update { state ->
            state.copy(
                feedItems = state.feedItems.map {
                    if (it.itemType == "journal" && it.entityId == item.entityId) {
                        it.copy(isBookmarked = !wasBookmarked)
                    } else it
                }
            )
        }
        viewModelScope.launch {
            if (learningRepository.toggleBookmark(item.entityId, wasBookmarked) is ApiResult.Error) {
                _uiState.update { state ->
                    state.copy(
                        feedItems = state.feedItems.map {
                            if (it.itemType == "journal" && it.entityId == item.entityId) item else it
                        }
                    )
                }
            }
        }
    }
}
