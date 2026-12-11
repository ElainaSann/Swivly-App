package com.silokusuma.swivly.ui.navigation

object SwivlyRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val FORGOT_PASSWORD = "forgot_password"

    // Main 5 tabs
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val CREATE_MENU = "create_menu"
    const val GROUPS = "groups"
    const val PROFILE = "profile"

    // Secondary screens
    const val GOAL_DETAIL = "goal_detail/{goalId}"
    const val CREATE_GOAL = "create_goal?groupId={groupId}"
    const val EDIT_GOAL = "edit_goal/{goalId}"
    const val PROGRESS_JOURNAL = "progress_journal?journalId={journalId}&goalId={goalId}"
    const val CREATE_JOURNAL = "create_journal?goalId={goalId}&groupId={groupId}"
    const val GROUP_DETAIL = "group_detail/{groupId}"
    const val CREATE_GROUP = "create_group"
    const val GROUP_CHALLENGE = "group_challenge?groupId={groupId}"
    const val CHALLENGE_DETAIL = "challenge_detail/{challengeId}"
    const val NOTIFICATIONS = "notifications"
    const val USER_PROFILE = "user_profile/{userId}"
    const val EDIT_PROFILE = "edit_profile"
    const val SETTINGS = "settings"

    fun goalDetail(goalId: Long) = "goal_detail/$goalId"
    fun createGoal(groupId: Long? = null) = if (groupId != null) "create_goal?groupId=$groupId" else "create_goal"
    fun editGoal(goalId: Long) = "edit_goal/$goalId"
    fun progressJournal(journalId: Long? = null, goalId: Long? = null): String {
        val params = buildList {
            if (journalId != null) add("journalId=$journalId")
            if (goalId != null) add("goalId=$goalId")
        }
        return if (params.isEmpty()) "progress_journal" else "progress_journal?${params.joinToString("&")}"
    }
    fun createJournal(goalId: Long? = null, groupId: Long? = null): String {
        val params = buildList {
            if (goalId != null) add("goalId=$goalId")
            if (groupId != null) add("groupId=$groupId")
        }
        return if (params.isEmpty()) "create_journal" else "create_journal?${params.joinToString("&")}"
    }
    fun groupDetail(groupId: Long) = "group_detail/$groupId"
    fun groupChallenge(groupId: Long? = null) = if (groupId != null) "group_challenge?groupId=$groupId" else "group_challenge"
    fun challengeDetail(challengeId: Long) = "challenge_detail/$challengeId"
    fun userProfile(userId: Long) = "user_profile/$userId"
}
