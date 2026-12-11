package com.silokusuma.swivly.data.repository

import android.content.Context
import android.net.Uri
import com.silokusuma.swivly.data.remote.CommentDto
import com.silokusuma.swivly.data.remote.CreateCommentRequest
import com.silokusuma.swivly.data.remote.CreateJournalRequest
import com.silokusuma.swivly.data.remote.ExploreResponseDto
import com.silokusuma.swivly.data.remote.FeedResponseDto
import com.silokusuma.swivly.data.remote.GoalDetailDataDto
import com.silokusuma.swivly.data.remote.GoalDto
import com.silokusuma.swivly.data.remote.GoalProgressUpdateResponseDto
import com.silokusuma.swivly.data.remote.GoalRequest
import com.silokusuma.swivly.data.remote.JournalDto
import com.silokusuma.swivly.data.remote.PagedItemsDto
import com.silokusuma.swivly.data.remote.SwivlyApiService
import com.silokusuma.swivly.data.remote.UpdateGoalProgressRequest
import com.silokusuma.swivly.data.remote.UpdateGoalStatusRequest
import com.silokusuma.swivly.data.remote.UploadResultDto
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class LearningRepository(
    private val api: SwivlyApiService,
    private val context: Context
) {
    suspend fun getFeed(page: Int = 1): ApiResult<FeedResponseDto> =
        safeApiCall { api.getFeed(page = page) }

    suspend fun explore(query: String = "", category: String = "", type: String = "all"): ApiResult<ExploreResponseDto> =
        safeApiCall { api.explore(query = query, category = category, type = type) }

    suspend fun getGoals(status: String? = null, category: String? = null, userId: Long? = null, page: Int = 1): ApiResult<PagedItemsDto<GoalDto>> =
        safeApiCall { api.getGoals(status = status, category = category, userId = userId, page = page) }

    suspend fun getGoalDetail(goalId: Long): ApiResult<GoalDetailDataDto> =
        safeApiCall { api.getGoalDetail(goalId) }

    suspend fun createGoal(request: GoalRequest): ApiResult<GoalDto> =
        safeApiCall { api.createGoal(request) }

    suspend fun updateGoal(goalId: Long, request: GoalRequest): ApiResult<GoalDto> =
        safeApiCall { api.updateGoal(goalId, request) }

    suspend fun deleteGoal(goalId: Long): ApiResult<Unit> =
        when (val res = safeApiCall { api.deleteGoal(goalId) }) {
            is ApiResult.Success -> ApiResult.Success(Unit, res.message)
            is ApiResult.Error -> res
        }

    suspend fun updateGoalProgress(goalId: Long, currentProgress: Double?, delta: Double?, note: String): ApiResult<GoalProgressUpdateResponseDto> =
        safeApiCall { api.updateGoalProgress(goalId, UpdateGoalProgressRequest(currentProgress, delta, note)) }

    suspend fun updateGoalStatus(goalId: Long, status: String): ApiResult<GoalDto> =
        safeApiCall { api.updateGoalStatus(goalId, UpdateGoalStatusRequest(status)) }

    suspend fun getJournals(goalId: Long? = null, userId: Long? = null, bookmarked: Boolean = false, page: Int = 1): ApiResult<PagedItemsDto<JournalDto>> =
        safeApiCall { api.getJournals(goalId = goalId, userId = userId, bookmarked = if (bookmarked) 1 else null, page = page) }

    suspend fun createJournal(request: CreateJournalRequest): ApiResult<JournalDto> =
        safeApiCall { api.createJournal(request) }

    suspend fun deleteJournal(journalId: Long): ApiResult<Unit> =
        when (val res = safeApiCall { api.deleteJournal(journalId) }) {
            is ApiResult.Success -> ApiResult.Success(Unit, res.message)
            is ApiResult.Error -> res
        }

    suspend fun toggleLike(journalId: Long, currentlyLiked: Boolean): ApiResult<JournalDto> =
        safeApiCall { if (currentlyLiked) api.unlikeJournal(journalId) else api.likeJournal(journalId) }

    suspend fun toggleBookmark(journalId: Long, currentlyBookmarked: Boolean): ApiResult<JournalDto> =
        safeApiCall { if (currentlyBookmarked) api.unbookmarkJournal(journalId) else api.bookmarkJournal(journalId) }

    suspend fun getComments(journalId: Long): ApiResult<PagedItemsDto<CommentDto>> =
        safeApiCall { api.getJournalComments(journalId) }

    suspend fun addComment(journalId: Long, body: String): ApiResult<CommentDto> =
        safeApiCall { api.addComment(journalId, CreateCommentRequest(body)) }

    suspend fun uploadImageUri(uri: Uri): ApiResult<UploadResultDto> {
        return try {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri) ?: "image/jpeg"
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return ApiResult.Error("Gagal membaca file yang dipilih.")
            val ext = when {
                mimeType.contains("png") -> "png"
                mimeType.contains("webp") -> "webp"
                mimeType.contains("pdf") -> "pdf"
                else -> "jpg"
            }
            val body = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            val part = MultipartBody.Part.createFormData("file", "swivly_${System.currentTimeMillis()}.$ext", body)
            safeApiCall { api.uploadMedia(part) }
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Gagal memproses file unggahan.")
        }
    }
}
