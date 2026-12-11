package com.silokusuma.swivly.data.repository

import com.silokusuma.swivly.data.local.SessionManager
import com.silokusuma.swivly.data.remote.ChallengeDetailDataDto
import com.silokusuma.swivly.data.remote.ChallengeDto
import com.silokusuma.swivly.data.remote.ChallengeProgressRequest
import com.silokusuma.swivly.data.remote.CreateChallengeRequest
import com.silokusuma.swivly.data.remote.CreateGroupRequest
import com.silokusuma.swivly.data.remote.GroupDetailDataDto
import com.silokusuma.swivly.data.remote.GroupDto
import com.silokusuma.swivly.data.remote.GroupMemberDto
import com.silokusuma.swivly.data.remote.InviteMemberRequest
import com.silokusuma.swivly.data.remote.JoinGroupRequest
import com.silokusuma.swivly.data.remote.LeaderboardDataDto
import com.silokusuma.swivly.data.remote.NotificationsPageDto
import com.silokusuma.swivly.data.remote.PagedItemsDto
import com.silokusuma.swivly.data.remote.SwivlyApiService
import com.silokusuma.swivly.data.remote.UpdateProfileRequest
import com.silokusuma.swivly.data.remote.UserDetailDataDto
import com.silokusuma.swivly.data.remote.UserDto

class CommunityRepository(
    private val api: SwivlyApiService,
    private val sessionManager: SessionManager
) {
    suspend fun getGroups(filter: String = "all", query: String = "", category: String = ""): ApiResult<PagedItemsDto<GroupDto>> =
        safeApiCall { api.getGroups(filter = filter, query = query, category = category) }

    suspend fun getGroupDetail(groupId: Long): ApiResult<GroupDetailDataDto> =
        safeApiCall { api.getGroupDetail(groupId) }

    suspend fun createGroup(request: CreateGroupRequest): ApiResult<GroupDto> =
        safeApiCall { api.createGroup(request) }

    suspend fun joinGroup(groupId: Long, inviteCode: String = ""): ApiResult<GroupDto> =
        safeApiCall { api.joinGroup(groupId, JoinGroupRequest(inviteCode)) }

    suspend fun joinGroupByCode(inviteCode: String): ApiResult<GroupDto> =
        safeApiCall { api.joinGroupByCode(JoinGroupRequest(inviteCode.trim())) }

    suspend fun inviteMember(groupId: Long, username: String): ApiResult<Map<String, String>> =
        safeApiCall { api.inviteToGroup(groupId, InviteMemberRequest(username.trim())) }

    suspend fun leaveGroup(groupId: Long): ApiResult<Unit> =
        when (val res = safeApiCall { api.leaveGroup(groupId) }) {
            is ApiResult.Success -> ApiResult.Success(Unit, res.message)
            is ApiResult.Error -> res
        }

    suspend fun getGroupMembers(groupId: Long): ApiResult<PagedItemsDto<GroupMemberDto>> =
        safeApiCall { api.getGroupMembers(groupId) }

    suspend fun getChallenges(groupId: Long? = null, status: String? = null): ApiResult<PagedItemsDto<ChallengeDto>> =
        safeApiCall { api.getChallenges(groupId = groupId, status = status) }

    suspend fun getChallengeDetail(challengeId: Long): ApiResult<ChallengeDetailDataDto> =
        safeApiCall { api.getChallengeDetail(challengeId) }

    suspend fun createChallenge(request: CreateChallengeRequest): ApiResult<ChallengeDto> =
        safeApiCall { api.createChallenge(request) }

    suspend fun joinChallenge(challengeId: Long): ApiResult<ChallengeDto> =
        safeApiCall { api.joinChallenge(challengeId) }

    suspend fun submitChallengeProgress(challengeId: Long, delta: Double, note: String): ApiResult<ChallengeDto> =
        safeApiCall { api.submitChallengeProgress(challengeId, ChallengeProgressRequest(delta, note)) }

    suspend fun getChallengeLeaderboard(challengeId: Long): ApiResult<LeaderboardDataDto> =
        safeApiCall { api.getChallengeLeaderboard(challengeId) }

    suspend fun getNotifications(page: Int = 1): ApiResult<NotificationsPageDto> =
        safeApiCall { api.getNotifications(page) }

    suspend fun markNotificationRead(id: Long): ApiResult<Map<String, Any>> =
        safeApiCall { api.markNotificationRead(id) }

    suspend fun markAllNotificationsRead(): ApiResult<Map<String, Int>> =
        safeApiCall { api.markAllNotificationsRead() }

    suspend fun getUserProfile(userId: Long): ApiResult<UserDetailDataDto> =
        safeApiCall { api.getUser(userId) }

    suspend fun updateMyProfile(request: UpdateProfileRequest): ApiResult<UserDto> {
        val res = safeApiCall { api.updateMe(request) }
        if (res is ApiResult.Success) {
            sessionManager.updateCachedProfile(res.data.name, res.data.username, res.data.avatarUrl)
        }
        return res
    }

    suspend fun toggleFollow(userId: Long, currentlyFollowing: Boolean): ApiResult<Map<String, Boolean>> =
        safeApiCall { if (currentlyFollowing) api.unfollowUser(userId) else api.followUser(userId) }
}
