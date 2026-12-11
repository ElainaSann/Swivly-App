package com.silokusuma.swivly.data.remote

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface SwivlyApiService {

    // AUTH
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): ApiResponse<AuthDataDto>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): ApiResponse<AuthDataDto>

    @POST("auth/logout")
    suspend fun logout(): ApiResponse<Any?>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body body: ForgotPasswordRequest): ApiResponse<ForgotPasswordResponseDto>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body body: ResetPasswordRequest): ApiResponse<Any?>

    @GET("auth/me")
    suspend fun me(): ApiResponse<UserDto>

    // UPLOADS
    @Multipart
    @POST("uploads")
    suspend fun uploadMedia(@Part file: MultipartBody.Part): ApiResponse<UploadResultDto>

    // USERS
    @GET("users/{id}")
    suspend fun getUser(@Path("id") userId: Long): ApiResponse<UserDetailDataDto>

    @PUT("users/me")
    suspend fun updateMe(@Body body: UpdateProfileRequest): ApiResponse<UserDto>

    @GET("users/search")
    suspend fun searchUsers(
        @Query("q") query: String = "",
        @Query("page") page: Int = 1
    ): ApiResponse<PagedItemsDto<UserDto>>

    @POST("users/{id}/follow")
    suspend fun followUser(@Path("id") userId: Long): ApiResponse<Map<String, Boolean>>

    @DELETE("users/{id}/follow")
    suspend fun unfollowUser(@Path("id") userId: Long): ApiResponse<Map<String, Boolean>>

    // GOALS
    @GET("goals")
    suspend fun getGoals(
        @Query("status") status: String? = null,
        @Query("category") category: String? = null,
        @Query("user_id") userId: Long? = null,
        @Query("page") page: Int = 1
    ): ApiResponse<PagedItemsDto<GoalDto>>

    @POST("goals")
    suspend fun createGoal(@Body body: GoalRequest): ApiResponse<GoalDto>

    @GET("goals/{id}")
    suspend fun getGoalDetail(@Path("id") goalId: Long): ApiResponse<GoalDetailDataDto>

    @PUT("goals/{id}")
    suspend fun updateGoal(@Path("id") goalId: Long, @Body body: GoalRequest): ApiResponse<GoalDto>

    @DELETE("goals/{id}")
    suspend fun deleteGoal(@Path("id") goalId: Long): ApiResponse<Any?>

    @PATCH("goals/{id}/progress")
    suspend fun updateGoalProgress(
        @Path("id") goalId: Long,
        @Body body: UpdateGoalProgressRequest
    ): ApiResponse<GoalProgressUpdateResponseDto>

    @PATCH("goals/{id}/status")
    suspend fun updateGoalStatus(
        @Path("id") goalId: Long,
        @Body body: UpdateGoalStatusRequest
    ): ApiResponse<GoalDto>

    // JOURNALS
    @GET("journals")
    suspend fun getJournals(
        @Query("goal_id") goalId: Long? = null,
        @Query("user_id") userId: Long? = null,
        @Query("bookmarked") bookmarked: Int? = null,
        @Query("page") page: Int = 1
    ): ApiResponse<PagedItemsDto<JournalDto>>

    @POST("journals")
    suspend fun createJournal(@Body body: CreateJournalRequest): ApiResponse<JournalDto>

    @GET("journals/{id}")
    suspend fun getJournal(@Path("id") journalId: Long): ApiResponse<JournalDto>

    @DELETE("journals/{id}")
    suspend fun deleteJournal(@Path("id") journalId: Long): ApiResponse<Any?>

    @POST("journals/{id}/like")
    suspend fun likeJournal(@Path("id") journalId: Long): ApiResponse<JournalDto>

    @DELETE("journals/{id}/like")
    suspend fun unlikeJournal(@Path("id") journalId: Long): ApiResponse<JournalDto>

    @POST("journals/{id}/bookmark")
    suspend fun bookmarkJournal(@Path("id") journalId: Long): ApiResponse<JournalDto>

    @DELETE("journals/{id}/bookmark")
    suspend fun unbookmarkJournal(@Path("id") journalId: Long): ApiResponse<JournalDto>

    @GET("journals/{id}/comments")
    suspend fun getJournalComments(@Path("id") journalId: Long): ApiResponse<PagedItemsDto<CommentDto>>

    @POST("journals/{id}/comments")
    suspend fun addComment(
        @Path("id") journalId: Long,
        @Body body: CreateCommentRequest
    ): ApiResponse<CommentDto>

    // GROUPS
    @GET("groups")
    suspend fun getGroups(
        @Query("filter") filter: String = "all",
        @Query("q") query: String = "",
        @Query("category") category: String = "",
        @Query("page") page: Int = 1
    ): ApiResponse<PagedItemsDto<GroupDto>>

    @POST("groups")
    suspend fun createGroup(@Body body: CreateGroupRequest): ApiResponse<GroupDto>

    @POST("groups/join-by-code")
    suspend fun joinGroupByCode(@Body body: JoinGroupRequest): ApiResponse<GroupDto>

    @GET("groups/{id}")
    suspend fun getGroupDetail(@Path("id") groupId: Long): ApiResponse<GroupDetailDataDto>

    @PUT("groups/{id}")
    suspend fun updateGroup(@Path("id") groupId: Long, @Body body: CreateGroupRequest): ApiResponse<GroupDto>

    @DELETE("groups/{id}")
    suspend fun deleteGroup(@Path("id") groupId: Long): ApiResponse<Any?>

    @POST("groups/{id}/join")
    suspend fun joinGroup(@Path("id") groupId: Long, @Body body: JoinGroupRequest = JoinGroupRequest()): ApiResponse<GroupDto>

    @POST("groups/{id}/invite")
    suspend fun inviteToGroup(@Path("id") groupId: Long, @Body body: InviteMemberRequest): ApiResponse<Map<String, String>>

    @POST("groups/{id}/leave")
    suspend fun leaveGroup(@Path("id") groupId: Long): ApiResponse<Any?>

    @GET("groups/{id}/members")
    suspend fun getGroupMembers(@Path("id") groupId: Long): ApiResponse<PagedItemsDto<GroupMemberDto>>

    // CHALLENGES
    @GET("challenges")
    suspend fun getChallenges(
        @Query("group_id") groupId: Long? = null,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1
    ): ApiResponse<PagedItemsDto<ChallengeDto>>

    @POST("challenges")
    suspend fun createChallenge(@Body body: CreateChallengeRequest): ApiResponse<ChallengeDto>

    @GET("challenges/{id}")
    suspend fun getChallengeDetail(@Path("id") challengeId: Long): ApiResponse<ChallengeDetailDataDto>

    @POST("challenges/{id}/join")
    suspend fun joinChallenge(@Path("id") challengeId: Long): ApiResponse<ChallengeDto>

    @POST("challenges/{id}/progress")
    suspend fun submitChallengeProgress(
        @Path("id") challengeId: Long,
        @Body body: ChallengeProgressRequest
    ): ApiResponse<ChallengeDto>

    @GET("challenges/{id}/leaderboard")
    suspend fun getChallengeLeaderboard(@Path("id") challengeId: Long): ApiResponse<LeaderboardDataDto>

    // NOTIFICATIONS
    @GET("notifications")
    suspend fun getNotifications(@Query("page") page: Int = 1): ApiResponse<NotificationsPageDto>

    @PATCH("notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") notificationId: Long): ApiResponse<Map<String, Any>>

    @PATCH("notifications/read-all")
    suspend fun markAllNotificationsRead(): ApiResponse<Map<String, Int>>

    // FEED & EXPLORE
    @GET("feed")
    suspend fun getFeed(@Query("page") page: Int = 1, @Query("limit") limit: Int = 20): ApiResponse<FeedResponseDto>

    @GET("explore")
    suspend fun explore(
        @Query("q") query: String = "",
        @Query("category") category: String = "",
        @Query("type") type: String = "all"
    ): ApiResponse<ExploreResponseDto>

    // LIGHTWEIGHT OTA UPDATE PACKAGES
    @GET("update/")
    suspend fun getUpdateManifestRaw(): ResponseBody

    @GET("update/version.txt")
    suspend fun getUpdateVersionText(): ResponseBody

    @GET
    suspend fun downloadUpdatePackageRaw(@Url packageUrl: String): ResponseBody
}
