package com.silokusuma.swivly.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ApiResponse<T>(
    val success: Boolean = false,
    val message: String = "",
    val data: T? = null,
    val errors: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class AchievementDto(
    val code: String = "",
    val title: String = "",
    val description: String = ""
)

@JsonClass(generateAdapter = true)
data class UserDto(
    val id: Long = 0,
    val name: String = "",
    val username: String = "",
    val email: String? = null,
    val bio: String = "",
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "is_private") val isPrivate: Boolean = false,
    @Json(name = "followers_count") val followersCount: Int = 0,
    @Json(name = "following_count") val followingCount: Int = 0,
    @Json(name = "goals_completed") val goalsCompleted: Int = 0,
    @Json(name = "active_goals_count") val activeGoalsCount: Int = 0,
    @Json(name = "total_journals") val totalJournals: Int = 0,
    @Json(name = "total_study_minutes") val totalStudyMinutes: Int = 0,
    @Json(name = "unread_notifications") val unreadNotifications: Int = 0,
    @Json(name = "is_following") val isFollowing: Boolean = false,
    val achievements: List<AchievementDto> = emptyList(),
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class AuthorSummaryDto(
    val id: Long = 0,
    val name: String = "",
    val username: String = "",
    @Json(name = "avatar_url") val avatarUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthDataDto(
    val token: String = "",
    @Json(name = "expires_at") val expiresAt: String = "",
    val user: UserDto = UserDto()
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordResponseDto(
    @Json(name = "mail_service_available") val mailServiceAvailable: Boolean = false,
    @Json(name = "email_sent") val emailSent: Boolean = false
)

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val name: String,
    val username: String,
    val email: String,
    val password: String,
    @Json(name = "device_name") val deviceName: String = "Android"
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val identifier: String,
    val password: String,
    @Json(name = "device_name") val deviceName: String = "Android"
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordRequest(val email: String)

@JsonClass(generateAdapter = true)
data class ResetPasswordRequest(val token: String, val password: String)

@JsonClass(generateAdapter = true)
data class UpdateProfileRequest(
    val name: String,
    val username: String,
    val bio: String,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "is_private") val isPrivate: Boolean = false
)

@JsonClass(generateAdapter = true)
data class UploadResultDto(
    val url: String = "",
    @Json(name = "mime_type") val mimeType: String = "",
    val size: Long = 0
)

@JsonClass(generateAdapter = true)
data class GoalDto(
    val id: Long = 0,
    @Json(name = "user_id") val userId: Long = 0,
    @Json(name = "group_id") val groupId: Long? = null,
    val title: String = "",
    val description: String = "",
    val category: String = "General",
    @Json(name = "target_date") val targetDate: String? = null,
    val priority: String = "medium",
    @Json(name = "target_progress") val targetProgress: Double = 100.0,
    @Json(name = "current_progress") val currentProgress: Double = 0.0,
    @Json(name = "progress_percent") val progressPercent: Double = 0.0,
    val unit: String = "%",
    val status: String = "active",
    val visibility: String = "public",
    @Json(name = "cover_url") val coverUrl: String? = null,
    @Json(name = "completed_at") val completedAt: String? = null,
    @Json(name = "created_at") val createdAt: String = "",
    @Json(name = "updated_at") val updatedAt: String = "",
    val author: AuthorSummaryDto? = null
)

@JsonClass(generateAdapter = true)
data class GoalProgressDto(
    val id: Long = 0,
    @Json(name = "goal_id") val goalId: Long = 0,
    @Json(name = "previous_value") val previousValue: Double = 0.0,
    @Json(name = "new_value") val newValue: Double = 0.0,
    @Json(name = "delta_value") val deltaValue: Double = 0.0,
    val note: String = "",
    val source: String = "manual",
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class GoalDetailDataDto(
    val goal: GoalDto = GoalDto(),
    @Json(name = "progress_history") val progressHistory: List<GoalProgressDto> = emptyList(),
    val journals: List<JournalDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GoalProgressUpdateResponseDto(
    val goal: GoalDto = GoalDto(),
    val history: List<GoalProgressDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GoalRequest(
    val title: String,
    val description: String,
    val category: String,
    @Json(name = "target_date") val targetDate: String? = null,
    val priority: String = "medium",
    @Json(name = "target_progress") val targetProgress: Double = 100.0,
    @Json(name = "current_progress") val currentProgress: Double = 0.0,
    val unit: String = "%",
    val visibility: String = "public",
    @Json(name = "cover_url") val coverUrl: String? = null,
    @Json(name = "group_id") val groupId: Long? = null
)

@JsonClass(generateAdapter = true)
data class UpdateGoalProgressRequest(
    @Json(name = "current_progress") val currentProgress: Double? = null,
    val delta: Double? = null,
    val note: String = ""
)

@JsonClass(generateAdapter = true)
data class UpdateGoalStatusRequest(val status: String)

@JsonClass(generateAdapter = true)
data class JournalDto(
    val id: Long = 0,
    @Json(name = "user_id") val userId: Long = 0,
    @Json(name = "goal_id") val goalId: Long? = null,
    @Json(name = "goal_title") val goalTitle: String? = null,
    @Json(name = "group_id") val groupId: Long? = null,
    @Json(name = "what_learned") val whatLearned: String = "",
    val understood: String = "",
    val difficulties: String = "",
    @Json(name = "duration_minutes") val durationMinutes: Int = 30,
    @Json(name = "photo_url") val photoUrl: String? = null,
    @Json(name = "attachment_url") val attachmentUrl: String? = null,
    val visibility: String = "public",
    @Json(name = "likes_count") val likesCount: Int = 0,
    @Json(name = "comments_count") val commentsCount: Int = 0,
    @Json(name = "is_liked") val isLiked: Boolean = false,
    @Json(name = "is_bookmarked") val isBookmarked: Boolean = false,
    @Json(name = "created_at") val createdAt: String = "",
    val author: AuthorSummaryDto = AuthorSummaryDto()
)

@JsonClass(generateAdapter = true)
data class CreateJournalRequest(
    @Json(name = "goal_id") val goalId: Long? = null,
    @Json(name = "group_id") val groupId: Long? = null,
    @Json(name = "what_learned") val whatLearned: String,
    val understood: String = "",
    val difficulties: String = "",
    @Json(name = "duration_minutes") val durationMinutes: Int = 30,
    @Json(name = "photo_url") val photoUrl: String? = null,
    @Json(name = "attachment_url") val attachmentUrl: String? = null,
    val visibility: String = "public",
    @Json(name = "progress_increment") val progressIncrement: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class CommentDto(
    val id: Long = 0,
    @Json(name = "journal_id") val journalId: Long = 0,
    val body: String = "",
    @Json(name = "created_at") val createdAt: String = "",
    val author: AuthorSummaryDto = AuthorSummaryDto()
)

@JsonClass(generateAdapter = true)
data class CreateCommentRequest(val body: String)

@JsonClass(generateAdapter = true)
data class GroupDto(
    val id: Long = 0,
    @Json(name = "owner_id") val ownerId: Long = 0,
    val name: String = "",
    val description: String = "",
    val category: String = "General",
    @Json(name = "photo_url") val photoUrl: String? = null,
    @Json(name = "invite_code") val inviteCode: String = "",
    @Json(name = "target_summary") val targetSummary: String = "",
    @Json(name = "is_public") val isPublic: Boolean = true,
    @Json(name = "members_count") val membersCount: Int = 0,
    @Json(name = "overall_progress") val overallProgress: Double = 0.0,
    @Json(name = "my_role") val myRole: String? = null,
    @Json(name = "is_member") val isMember: Boolean = false,
    @Json(name = "owner_name") val ownerName: String = "",
    @Json(name = "owner_username") val ownerUsername: String = ""
)

@JsonClass(generateAdapter = true)
data class CreateGroupRequest(
    val name: String,
    val description: String = "",
    val category: String = "General",
    @Json(name = "target_summary") val targetSummary: String = "",
    @Json(name = "photo_url") val photoUrl: String? = null,
    @Json(name = "is_public") val isPublic: Boolean = true
)

@JsonClass(generateAdapter = true)
data class JoinGroupRequest(@Json(name = "invite_code") val inviteCode: String = "")

@JsonClass(generateAdapter = true)
data class InviteMemberRequest(val username: String)

@JsonClass(generateAdapter = true)
data class GroupMemberDto(
    @Json(name = "user_id") val userId: Long = 0,
    val name: String = "",
    val username: String = "",
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    val role: String = "member",
    @Json(name = "joined_at") val joinedAt: String = "",
    @Json(name = "completed_goals") val completedGoals: Int = 0,
    @Json(name = "avg_progress") val avgProgress: Double = 0.0,
    @Json(name = "study_minutes") val studyMinutes: Int = 0
)

@JsonClass(generateAdapter = true)
data class GroupDetailDataDto(
    val group: GroupDto = GroupDto(),
    val goals: List<GoalDto> = emptyList(),
    val challenges: List<ChallengeDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ChallengeDto(
    val id: Long = 0,
    @Json(name = "group_id") val groupId: Long = 0,
    @Json(name = "group_name") val groupName: String = "",
    @Json(name = "creator_id") val creatorId: Long = 0,
    val title: String = "",
    val description: String = "",
    @Json(name = "duration_days") val durationDays: Int = 7,
    @Json(name = "target_value") val targetValue: Double = 7.0,
    val unit: String = "sesi",
    @Json(name = "start_date") val startDate: String = "",
    @Json(name = "end_date") val endDate: String = "",
    val status: String = "active",
    @Json(name = "participants_count") val participantsCount: Int = 0,
    @Json(name = "avg_completion_rate") val avgCompletionRate: Double = 0.0,
    @Json(name = "my_progress") val myProgress: Double = 0.0,
    @Json(name = "my_completion_rate") val myCompletionRate: Double = 0.0,
    @Json(name = "is_joined") val isJoined: Boolean = false
)

@JsonClass(generateAdapter = true)
data class CreateChallengeRequest(
    @Json(name = "group_id") val groupId: Long,
    val title: String,
    val description: String = "",
    @Json(name = "duration_days") val durationDays: Int = 7,
    @Json(name = "target_value") val targetValue: Double = 7.0,
    val unit: String = "sesi"
)

@JsonClass(generateAdapter = true)
data class ChallengeProgressRequest(
    @Json(name = "progress_delta") val progressDelta: Double,
    val note: String = ""
)

@JsonClass(generateAdapter = true)
data class ChallengeUpdateLogDto(
    val id: Long = 0,
    @Json(name = "user_id") val userId: Long = 0,
    @Json(name = "user_name") val userName: String = "",
    @Json(name = "user_username") val userUsername: String = "",
    @Json(name = "progress_delta") val progressDelta: Double = 0.0,
    @Json(name = "cumulative_value") val cumulativeValue: Double = 0.0,
    val note: String = "",
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class ChallengeDetailDataDto(
    val challenge: ChallengeDto = ChallengeDto(),
    @Json(name = "recent_updates") val recentUpdates: List<ChallengeUpdateLogDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class LeaderboardEntryDto(
    val rank: Int = 1,
    @Json(name = "user_id") val userId: Long = 0,
    val name: String = "",
    val username: String = "",
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "total_progress") val totalProgress: Double = 0.0,
    @Json(name = "completion_rate") val completionRate: Double = 0.0,
    @Json(name = "completed_at") val completedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class LeaderboardDataDto(
    val challenge: ChallengeDto = ChallengeDto(),
    val items: List<LeaderboardEntryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class NotificationDto(
    val id: Long = 0,
    val type: String = "",
    val title: String = "",
    val body: String = "",
    @Json(name = "entity_type") val entityType: String? = null,
    @Json(name = "entity_id") val entityId: Long? = null,
    @Json(name = "is_read") val isRead: Boolean = false,
    @Json(name = "created_at") val createdAt: String = "",
    val actor: AuthorSummaryDto? = null
)

@JsonClass(generateAdapter = true)
data class NotificationsPageDto(
    val items: List<NotificationDto> = emptyList(),
    @Json(name = "unread_count") val unreadCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class DashboardSummaryDto(
    @Json(name = "active_goals") val activeGoals: Int = 0,
    @Json(name = "completed_goals") val completedGoals: Int = 0,
    @Json(name = "overall_progress") val overallProgress: Double = 0.0,
    @Json(name = "total_study_minutes") val totalStudyMinutes: Int = 0,
    @Json(name = "unread_notifications") val unreadNotifications: Int = 0
)

@JsonClass(generateAdapter = true)
data class FeedItemDto(
    @Json(name = "item_type") val itemType: String = "journal",
    @Json(name = "entity_id") val entityId: Long = 0,
    @Json(name = "created_at") val createdAt: String = "",
    val author: AuthorSummaryDto = AuthorSummaryDto(),
    @Json(name = "goal_id") val goalId: Long? = null,
    @Json(name = "goal_title") val goalTitle: String? = null,
    val category: String? = null,
    @Json(name = "group_id") val groupId: Long? = null,
    @Json(name = "group_name") val groupName: String? = null,
    val title: String = "",
    val subtitle: String = "",
    @Json(name = "extra_text") val extraText: String = "",
    @Json(name = "duration_minutes") val durationMinutes: Int = 0,
    @Json(name = "media_url") val mediaUrl: String? = null,
    @Json(name = "progress_percent") val progressPercent: Double = 0.0,
    val status: String = "",
    @Json(name = "likes_count") val likesCount: Int = 0,
    @Json(name = "comments_count") val commentsCount: Int = 0,
    @Json(name = "is_liked") val isLiked: Boolean = false,
    @Json(name = "is_bookmarked") val isBookmarked: Boolean = false
)

@JsonClass(generateAdapter = true)
data class FeedResponseDto(
    val summary: DashboardSummaryDto = DashboardSummaryDto(),
    val items: List<FeedItemDto> = emptyList(),
    val page: Int = 1
)

@JsonClass(generateAdapter = true)
data class ExploreResponseDto(
    val users: List<UserDto> = emptyList(),
    val groups: List<GroupDto> = emptyList(),
    val challenges: List<ChallengeDto> = emptyList(),
    val goals: List<GoalDto> = emptyList(),
    val journals: List<JournalDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class UserDetailDataDto(
    val user: UserDto = UserDto(),
    val goals: List<GoalDto> = emptyList(),
    val journals: List<JournalDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PagedItemsDto<T>(
    val items: List<T> = emptyList(),
    val page: Int = 1,
    val limit: Int = 20
)

@JsonClass(generateAdapter = true)
data class ToastUiPatchDto(
    @Json(name = "toast_border_enabled") val toastBorderEnabled: Boolean = false,
    @Json(name = "toast_shadow_elevation_dp") val toastShadowElevationDp: Int = 16,
    @Json(name = "toast_corner_radius_dp") val toastCornerRadiusDp: Int = 50
)

@JsonClass(generateAdapter = true)
data class UpdateManifestDto(
    @Json(name = "latest_version") val latestVersion: String = "1.0",
    @Json(name = "target_base_version") val targetBaseVersion: String = "1.0",
    @Json(name = "min_base_version") val minBaseVersion: String = "1.0",
    @Json(name = "force_update") val forceUpdate: Boolean = false,
    @Json(name = "package_name") val packageName: String = "",
    @Json(name = "package_url") val packageUrl: String = "",
    @Json(name = "package_size_bytes") val packageSizeBytes: Long = 0L,
    @Json(name = "released_at") val releasedAt: String = "",
    val title: String = "",
    @Json(name = "release_notes") val releaseNotes: String = "",
    @Json(name = "ui_patch") val uiPatch: ToastUiPatchDto? = null
)

@JsonClass(generateAdapter = true)
data class UpdatePackageDto(
    val version: String = "1.0",
    @Json(name = "min_base_version") val minBaseVersion: String = "1.0",
    @Json(name = "target_base_version") val targetBaseVersion: String = "1.0",
    @Json(name = "package_type") val packageType: String = "ui_config_patch",
    val title: String = "",
    val changelog: List<String> = emptyList(),
    @Json(name = "ui_patch") val uiPatch: ToastUiPatchDto = ToastUiPatchDto()
)

