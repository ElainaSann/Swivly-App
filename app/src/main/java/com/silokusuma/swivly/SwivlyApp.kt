package com.silokusuma.swivly

import android.content.Context
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.silokusuma.swivly.data.local.SessionManager
import com.silokusuma.swivly.data.remote.AuthInterceptor
import com.silokusuma.swivly.data.remote.NetworkClient
import com.silokusuma.swivly.data.repository.AuthRepository
import com.silokusuma.swivly.data.repository.CommunityRepository
import com.silokusuma.swivly.data.repository.LearningRepository
import com.silokusuma.swivly.data.repository.UpdateRepository
import com.silokusuma.swivly.ui.components.FloatingJellyNavBar
import com.silokusuma.swivly.ui.components.SwivlyBottomTabs
import com.silokusuma.swivly.ui.components.SwivlyToastHost
import com.silokusuma.swivly.ui.components.SwivlyUpdateDialog
import com.silokusuma.swivly.ui.navigation.SwivlyRoutes
import com.silokusuma.swivly.ui.screens.auth.AuthScreen
import com.silokusuma.swivly.ui.screens.auth.ForgotPasswordScreen
import com.silokusuma.swivly.ui.screens.auth.OnboardingScreen
import com.silokusuma.swivly.ui.screens.auth.SplashScreen
import com.silokusuma.swivly.ui.screens.challenges.ChallengeDetailScreen
import com.silokusuma.swivly.ui.screens.challenges.GroupChallengeScreen
import com.silokusuma.swivly.ui.screens.create.CreateMenuScreen
import com.silokusuma.swivly.ui.screens.explore.ExploreScreen
import com.silokusuma.swivly.ui.screens.goals.CreateEditGoalScreen
import com.silokusuma.swivly.ui.screens.goals.GoalDetailScreen
import com.silokusuma.swivly.ui.screens.groups.CreateGroupScreen
import com.silokusuma.swivly.ui.screens.groups.GroupDetailScreen
import com.silokusuma.swivly.ui.screens.groups.GroupListScreen
import com.silokusuma.swivly.ui.screens.home.HomeDashboardScreen
import com.silokusuma.swivly.ui.screens.journals.CreateJournalScreen
import com.silokusuma.swivly.ui.screens.journals.ProgressJournalScreen
import com.silokusuma.swivly.ui.screens.notifications.NotificationsScreen
import com.silokusuma.swivly.ui.screens.profile.EditProfileScreen
import com.silokusuma.swivly.ui.screens.profile.SettingsScreen
import com.silokusuma.swivly.ui.screens.profile.UserProfileScreen
import com.silokusuma.swivly.ui.viewmodel.AuthViewModel
import com.silokusuma.swivly.ui.viewmodel.ChallengeViewModel
import com.silokusuma.swivly.ui.viewmodel.ExploreViewModel
import com.silokusuma.swivly.ui.viewmodel.GoalViewModel
import com.silokusuma.swivly.ui.viewmodel.GroupViewModel
import com.silokusuma.swivly.ui.viewmodel.HomeViewModel
import com.silokusuma.swivly.ui.viewmodel.JournalViewModel
import com.silokusuma.swivly.ui.viewmodel.NotificationViewModel
import com.silokusuma.swivly.ui.viewmodel.ProfileViewModel
import com.silokusuma.swivly.ui.viewmodel.SessionDestination
import com.silokusuma.swivly.ui.viewmodel.UpdateUiState
import com.silokusuma.swivly.ui.viewmodel.UpdateViewModel

class SwivlyContainer(appContext: Context) {
    val sessionManager = SessionManager(appContext)
    val authInterceptor = AuthInterceptor(sessionManager)
    val apiService = NetworkClient.createApiService(authInterceptor)
    val authRepository = AuthRepository(apiService, sessionManager)
    val learningRepository = LearningRepository(apiService, appContext)
    val communityRepository = CommunityRepository(apiService, sessionManager)
    val updateRepository = UpdateRepository(apiService, sessionManager)

    val viewModelFactory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return when {
                modelClass.isAssignableFrom(AuthViewModel::class.java) ->
                    AuthViewModel(authRepository, sessionManager) as T
                modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                    HomeViewModel(authRepository, learningRepository, communityRepository) as T
                modelClass.isAssignableFrom(ExploreViewModel::class.java) ->
                    ExploreViewModel(learningRepository, communityRepository) as T
                modelClass.isAssignableFrom(GoalViewModel::class.java) ->
                    GoalViewModel(learningRepository) as T
                modelClass.isAssignableFrom(JournalViewModel::class.java) ->
                    JournalViewModel(learningRepository) as T
                modelClass.isAssignableFrom(GroupViewModel::class.java) ->
                    GroupViewModel(communityRepository, learningRepository) as T
                modelClass.isAssignableFrom(ChallengeViewModel::class.java) ->
                    ChallengeViewModel(communityRepository) as T
                modelClass.isAssignableFrom(NotificationViewModel::class.java) ->
                    NotificationViewModel(communityRepository) as T
                modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
                    ProfileViewModel(authRepository, communityRepository, learningRepository, sessionManager) as T
                modelClass.isAssignableFrom(UpdateViewModel::class.java) ->
                    UpdateViewModel(updateRepository) as T
                else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
            }
        }
    }
}

@Composable
fun SwivlyApp() {
    val appContext = LocalContext.current.applicationContext
    val container = remember { SwivlyContainer(appContext) }
    val authViewModel: AuthViewModel = viewModel(factory = container.viewModelFactory)
    val updateViewModel: UpdateViewModel = viewModel(factory = container.viewModelFactory)

    val sessionDest by authViewModel.sessionDestination.collectAsStateWithLifecycle()
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val updateUiState by updateViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        updateViewModel.checkForUpdate(userInitiated = false)
    }

    LaunchedEffect(Unit) {
        container.authInterceptor.unauthorizedEvents.collect {
            authViewModel.handleUnauthorized()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (sessionDest) {
            SessionDestination.Loading -> SplashScreen()
            SessionDestination.Onboarding -> {
                OnboardingScreen(onFinished = { authViewModel.completeOnboarding() })
            }
            SessionDestination.Auth -> {
                val authNav = rememberNavController()
                NavHost(
                    navController = authNav,
                    startDestination = SwivlyRoutes.LOGIN
                ) {
                    composable(SwivlyRoutes.LOGIN) {
                        AuthScreen(
                            uiState = authUiState,
                            initialSignUp = false,
                            onLogin = { id, pw -> authViewModel.login(id, pw) },
                            onRegister = { name, user, email, pw -> authViewModel.register(name, user, email, pw) },
                            onNavigateForgotPassword = {
                                authViewModel.clearTransientMessages()
                                authNav.navigate(SwivlyRoutes.FORGOT_PASSWORD)
                            },
                            onClearMessages = { authViewModel.clearTransientMessages() }
                        )
                    }
                    composable(SwivlyRoutes.FORGOT_PASSWORD) {
                        ForgotPasswordScreen(
                            uiState = authUiState,
                            onRequestReset = { email -> authViewModel.requestForgotPassword(email) },
                            onResetPassword = { tok, pw -> authViewModel.resetPassword(tok, pw) },
                            onBackToLogin = {
                                authViewModel.clearTransientMessages()
                                authNav.popBackStack()
                            }
                        )
                    }
                }
            }
            SessionDestination.Home -> {
                MainAuthenticatedShell(
                    container = container,
                    currentUserId = authUiState.currentUser?.id ?: 0L,
                    updateUiState = updateUiState,
                    onCheckUpdate = { updateViewModel.checkForUpdate(userInitiated = true) },
                    onLogout = { authViewModel.logout() }
                )
            }
        }

        if (updateUiState.updateAvailable && !updateUiState.isDismissed) {
            SwivlyUpdateDialog(
                uiState = updateUiState,
                onApplyUpdate = { updateViewModel.applyAvailableUpdate() },
                onDismiss = { updateViewModel.dismissUpdateDialog() }
            )
        }

        SwivlyToastHost(modifier = Modifier.align(Alignment.TopCenter))
    }
}

@Composable
private fun MainAuthenticatedShell(
    container: SwivlyContainer,
    currentUserId: Long,
    updateUiState: UpdateUiState,
    onCheckUpdate: () -> Unit,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()
    val homeViewModel: HomeViewModel = viewModel(factory = container.viewModelFactory)
    val exploreViewModel: ExploreViewModel = viewModel(factory = container.viewModelFactory)
    val goalViewModel: GoalViewModel = viewModel(factory = container.viewModelFactory)
    val journalViewModel: JournalViewModel = viewModel(factory = container.viewModelFactory)
    val groupViewModel: GroupViewModel = viewModel(factory = container.viewModelFactory)
    val challengeViewModel: ChallengeViewModel = viewModel(factory = container.viewModelFactory)
    val notificationViewModel: NotificationViewModel = viewModel(factory = container.viewModelFactory)
    val profileViewModel: ProfileViewModel = viewModel(factory = container.viewModelFactory)

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showFloatingNav = SwivlyBottomTabs.any { it.route == currentRoute }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = SwivlyRoutes.HOME,
            enterTransition = {
                fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, spring(stiffness = Spring.StiffnessMediumLow))
            },
            exitTransition = {
                fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
            },
            popEnterTransition = {
                fadeIn(spring(stiffness = Spring.StiffnessMediumLow))
            },
            popExitTransition = {
                fadeOut(spring(stiffness = Spring.StiffnessMediumLow)) +
                    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, spring(stiffness = Spring.StiffnessMediumLow))
            }
        ) {
            // 1. HOME DASHBOARD
            composable(SwivlyRoutes.HOME) {
                val state by homeViewModel.uiState.collectAsStateWithLifecycle()
                HomeDashboardScreen(
                    uiState = state,
                    onRefresh = { homeViewModel.loadDashboard(isRefresh = true) },
                    onLoadMore = { homeViewModel.loadMoreFeed() },
                    onOpenNotifications = { navController.navigate(SwivlyRoutes.NOTIFICATIONS) },
                    onOpenCreateGoal = { navController.navigate(SwivlyRoutes.createGoal()) },
                    onOpenCreateJournal = { navController.navigate(SwivlyRoutes.createJournal()) },
                    onOpenJournalsTimeline = { navController.navigate(SwivlyRoutes.progressJournal()) },
                    onOpenGoalDetail = { id -> navController.navigate(SwivlyRoutes.goalDetail(id)) },
                    onOpenChallengeDetail = { id -> navController.navigate(SwivlyRoutes.challengeDetail(id)) },
                    onOpenJournalComments = { id -> navController.navigate(SwivlyRoutes.progressJournal(journalId = id)) },
                    onOpenUserProfile = { id -> navController.navigate(SwivlyRoutes.userProfile(id)) },
                    onOpenGroupDetail = { id -> navController.navigate(SwivlyRoutes.groupDetail(id)) },
                    onToggleLike = { homeViewModel.toggleFeedLike(it) },
                    onToggleBookmark = { homeViewModel.toggleFeedBookmark(it) }
                )
            }

            // 2. EXPLORE
            composable(SwivlyRoutes.EXPLORE) {
                val state by exploreViewModel.uiState.collectAsStateWithLifecycle()
                ExploreScreen(
                    uiState = state,
                    onQueryChange = { exploreViewModel.updateQuery(it) },
                    onSearchSubmit = { exploreViewModel.search() },
                    onSelectCategory = { exploreViewModel.selectCategory(it) },
                    onSelectType = { exploreViewModel.selectType(it) },
                    onToggleFollow = { exploreViewModel.toggleFollow(it) },
                    onOpenUserProfile = { id -> navController.navigate(SwivlyRoutes.userProfile(id)) },
                    onOpenGroupDetail = { id -> navController.navigate(SwivlyRoutes.groupDetail(id)) },
                    onOpenChallengeDetail = { id -> navController.navigate(SwivlyRoutes.challengeDetail(id)) },
                    onOpenGoalDetail = { id -> navController.navigate(SwivlyRoutes.goalDetail(id)) },
                    onOpenJournalDetail = { id -> navController.navigate(SwivlyRoutes.progressJournal(journalId = id)) }
                )
            }

            // 3. CREATE MENU
            composable(SwivlyRoutes.CREATE_MENU) {
                CreateMenuScreen(
                    onCreateGoal = { navController.navigate(SwivlyRoutes.createGoal()) },
                    onCreateJournal = { navController.navigate(SwivlyRoutes.createJournal()) },
                    onCreateGroup = { navController.navigate(SwivlyRoutes.CREATE_GROUP) },
                    onOpenChallenges = { navController.navigate(SwivlyRoutes.groupChallenge()) }
                )
            }

            // 4. GROUP LIST
            composable(SwivlyRoutes.GROUPS) {
                val state by groupViewModel.listState.collectAsStateWithLifecycle()
                GroupListScreen(
                    uiState = state,
                    onFilterSelected = { groupViewModel.loadGroups(filter = it) },
                    onRefresh = { groupViewModel.loadGroups() },
                    onJoinByCode = { groupViewModel.joinByCode(it) },
                    onOpenGroupDetail = { id -> navController.navigate(SwivlyRoutes.groupDetail(id)) },
                    onCreateGroup = { navController.navigate(SwivlyRoutes.CREATE_GROUP) },
                    onOpenChallenges = { navController.navigate(SwivlyRoutes.groupChallenge()) }
                )
            }

            // 5. OWN PROFILE TAB
            composable(SwivlyRoutes.PROFILE) {
                val state by profileViewModel.profileState.collectAsStateWithLifecycle()
                UserProfileScreen(
                    targetUserId = null,
                    uiState = state,
                    onLoad = { profileViewModel.loadProfile(null) },
                    onBack = null,
                    onEditProfile = { navController.navigate(SwivlyRoutes.EDIT_PROFILE) },
                    onOpenSettings = { navController.navigate(SwivlyRoutes.SETTINGS) },
                    onToggleFollow = { _, _ -> },
                    onOpenGoalDetail = { id -> navController.navigate(SwivlyRoutes.goalDetail(id)) },
                    onOpenJournalDetail = { id -> navController.navigate(SwivlyRoutes.progressJournal(journalId = id)) }
                )
            }

            // GOAL DETAIL
            composable(
                route = SwivlyRoutes.GOAL_DETAIL,
                arguments = listOf(navArgument("goalId") { type = NavType.LongType })
            ) { backStack ->
                val goalId = backStack.arguments?.getLong("goalId") ?: 0L
                val state by goalViewModel.detailState.collectAsStateWithLifecycle()
                GoalDetailScreen(
                    goalId = goalId,
                    currentUserId = currentUserId,
                    uiState = state,
                    onLoad = { goalViewModel.loadGoalDetail(it) },
                    onBack = {
                        homeViewModel.loadDashboard(isRefresh = true)
                        navController.popBackStack()
                    },
                    onEdit = { id -> navController.navigate(SwivlyRoutes.editGoal(id)) },
                    onDelete = { id -> goalViewModel.deleteGoal(id) },
                    onUpdateProgress = { id, valNew, note -> goalViewModel.updateProgress(id, valNew, note) },
                    onUpdateStatus = { id, status -> goalViewModel.updateStatus(id, status) },
                    onLogJournalForGoal = { gId, grId -> navController.navigate(SwivlyRoutes.createJournal(gId, grId)) },
                    onOpenJournal = { jId -> navController.navigate(SwivlyRoutes.progressJournal(journalId = jId)) }
                )
            }

            // CREATE GOAL
            composable(
                route = SwivlyRoutes.CREATE_GOAL,
                arguments = listOf(navArgument("groupId") { type = NavType.StringType; nullable = true; defaultValue = null })
            ) { backStack ->
                val groupId = backStack.arguments?.getString("groupId")?.toLongOrNull()
                val state by goalViewModel.formState.collectAsStateWithLifecycle()
                CreateEditGoalScreen(
                    editingGoalId = null,
                    groupId = groupId,
                    uiState = state,
                    onInitCreate = { goalViewModel.initFormForCreate() },
                    onLoadEdit = {},
                    onUploadCover = { goalViewModel.uploadCover(it) },
                    onSave = { editId, title, desc, cat, tDate, prio, tProg, cProg, unit, vis, gId ->
                        goalViewModel.saveGoal(editId, title, desc, cat, tDate, prio, tProg, cProg, unit, vis, gId)
                    },
                    onSavedSuccess = {
                        homeViewModel.loadDashboard(isRefresh = true)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // EDIT GOAL
            composable(
                route = SwivlyRoutes.EDIT_GOAL,
                arguments = listOf(navArgument("goalId") { type = NavType.LongType })
            ) { backStack ->
                val goalId = backStack.arguments?.getLong("goalId") ?: 0L
                val state by goalViewModel.formState.collectAsStateWithLifecycle()
                CreateEditGoalScreen(
                    editingGoalId = goalId,
                    groupId = null,
                    uiState = state,
                    onInitCreate = {},
                    onLoadEdit = { goalViewModel.loadGoalForEdit(it) },
                    onUploadCover = { goalViewModel.uploadCover(it) },
                    onSave = { editId, title, desc, cat, tDate, prio, tProg, cProg, unit, vis, gId ->
                        goalViewModel.saveGoal(editId, title, desc, cat, tDate, prio, tProg, cProg, unit, vis, gId)
                    },
                    onSavedSuccess = {
                        goalViewModel.loadGoalDetail(goalId)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // PROGRESS JOURNAL
            composable(
                route = SwivlyRoutes.PROGRESS_JOURNAL,
                arguments = listOf(
                    navArgument("journalId") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("goalId") { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) { backStack ->
                val journalId = backStack.arguments?.getString("journalId")?.toLongOrNull()
                val goalId = backStack.arguments?.getString("goalId")?.toLongOrNull()
                val state by journalViewModel.uiState.collectAsStateWithLifecycle()
                ProgressJournalScreen(
                    initialJournalId = journalId,
                    goalId = goalId,
                    currentUserId = currentUserId,
                    uiState = state,
                    onLoad = { jId, gId, bm -> journalViewModel.loadJournals(jId, gId, bm) },
                    onBack = { navController.popBackStack() },
                    onCreateJournal = { navController.navigate(SwivlyRoutes.createJournal(goalId = goalId)) },
                    onSelectForComments = { journalViewModel.selectJournalForComments(it) },
                    onDismissComments = { journalViewModel.clearSelectedJournal() },
                    onPostComment = { jId, body -> journalViewModel.postComment(jId, body) },
                    onToggleLike = { journalViewModel.toggleLike(it) },
                    onToggleBookmark = { journalViewModel.toggleBookmark(it) },
                    onDeleteJournal = { journalViewModel.deleteJournal(it) },
                    onOpenUserProfile = { id -> navController.navigate(SwivlyRoutes.userProfile(id)) }
                )
            }

            // CREATE JOURNAL
            composable(
                route = SwivlyRoutes.CREATE_JOURNAL,
                arguments = listOf(
                    navArgument("goalId") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("groupId") { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) { backStack ->
                val goalId = backStack.arguments?.getString("goalId")?.toLongOrNull()
                val groupId = backStack.arguments?.getString("groupId")?.toLongOrNull()
                val state by journalViewModel.createState.collectAsStateWithLifecycle()
                CreateJournalScreen(
                    preselectedGoalId = goalId,
                    preselectedGroupId = groupId,
                    uiState = state,
                    onInit = { journalViewModel.initCreateJournal() },
                    onUploadPhoto = { journalViewModel.uploadPhoto(it) },
                    onSubmit = { gId, grId, wl, und, diff, dur, inc, att, vis ->
                        journalViewModel.submitJournal(gId, grId, wl, und, diff, dur, inc, att, vis)
                    },
                    onCreated = {
                        homeViewModel.loadDashboard(isRefresh = true)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // GROUP DETAIL
            composable(
                route = SwivlyRoutes.GROUP_DETAIL,
                arguments = listOf(navArgument("groupId") { type = NavType.LongType })
            ) { backStack ->
                val groupId = backStack.arguments?.getLong("groupId") ?: 0L
                val state by groupViewModel.detailState.collectAsStateWithLifecycle()
                GroupDetailScreen(
                    groupId = groupId,
                    uiState = state,
                    onLoad = { groupViewModel.loadGroupDetail(it) },
                    onBack = {
                        groupViewModel.loadGroups()
                        navController.popBackStack()
                    },
                    onJoinGroup = { groupViewModel.joinGroup(it) },
                    onInviteMember = { gId, uname -> groupViewModel.inviteMember(gId, uname) },
                    onLeaveGroup = { groupViewModel.leaveGroup(it) },
                    onCreateGroupGoal = { gId -> navController.navigate(SwivlyRoutes.createGoal(groupId = gId)) },
                    onOpenGoalDetail = { id -> navController.navigate(SwivlyRoutes.goalDetail(id)) },
                    onOpenChallenges = { gId -> navController.navigate(SwivlyRoutes.groupChallenge(groupId = gId)) },
                    onOpenChallengeDetail = { id -> navController.navigate(SwivlyRoutes.challengeDetail(id)) },
                    onOpenUserProfile = { id -> navController.navigate(SwivlyRoutes.userProfile(id)) }
                )
            }

            // CREATE GROUP
            composable(SwivlyRoutes.CREATE_GROUP) {
                val state by groupViewModel.createState.collectAsStateWithLifecycle()
                CreateGroupScreen(
                    uiState = state,
                    onInit = { groupViewModel.initCreateGroup() },
                    onUploadPhoto = { groupViewModel.uploadPhoto(it) },
                    onCreate = { name, desc, cat, tSum, pub ->
                        groupViewModel.createGroup(name, desc, cat, tSum, pub)
                    },
                    onCreated = { created ->
                        groupViewModel.loadGroups()
                        navController.popBackStack()
                        navController.navigate(SwivlyRoutes.groupDetail(created.id))
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // GROUP CHALLENGES
            composable(
                route = SwivlyRoutes.GROUP_CHALLENGE,
                arguments = listOf(navArgument("groupId") { type = NavType.StringType; nullable = true; defaultValue = null })
            ) { backStack ->
                val groupId = backStack.arguments?.getString("groupId")?.toLongOrNull()
                val state by challengeViewModel.listState.collectAsStateWithLifecycle()
                GroupChallengeScreen(
                    groupId = groupId,
                    uiState = state,
                    onLoad = { challengeViewModel.loadChallenges(it) },
                    onCreateChallenge = { gId, title, desc, days, target, unit ->
                        challengeViewModel.createChallenge(gId, title, desc, days, target, unit)
                    },
                    onOpenChallengeDetail = { id -> navController.navigate(SwivlyRoutes.challengeDetail(id)) },
                    onBack = { navController.popBackStack() }
                )
            }

            // CHALLENGE DETAIL
            composable(
                route = SwivlyRoutes.CHALLENGE_DETAIL,
                arguments = listOf(navArgument("challengeId") { type = NavType.LongType })
            ) { backStack ->
                val challengeId = backStack.arguments?.getLong("challengeId") ?: 0L
                val state by challengeViewModel.detailState.collectAsStateWithLifecycle()
                ChallengeDetailScreen(
                    challengeId = challengeId,
                    uiState = state,
                    onLoad = { challengeViewModel.loadChallengeDetail(it) },
                    onJoin = { challengeViewModel.joinChallenge(it) },
                    onSubmitProgress = { id, delta, note -> challengeViewModel.submitProgress(id, delta, note) },
                    onBack = { navController.popBackStack() }
                )
            }

            // NOTIFICATIONS
            composable(SwivlyRoutes.NOTIFICATIONS) {
                val state by notificationViewModel.uiState.collectAsStateWithLifecycle()
                NotificationsScreen(
                    uiState = state,
                    onLoad = { notificationViewModel.loadNotifications() },
                    onMarkRead = { notificationViewModel.markAsRead(it) },
                    onMarkAllRead = { notificationViewModel.markAllRead() },
                    onOpenEntity = { type, id ->
                        if (id != null) {
                            when (type) {
                                "journal" -> navController.navigate(SwivlyRoutes.progressJournal(journalId = id))
                                "group" -> navController.navigate(SwivlyRoutes.groupDetail(id))
                                "challenge" -> navController.navigate(SwivlyRoutes.challengeDetail(id))
                                "user" -> navController.navigate(SwivlyRoutes.userProfile(id))
                            }
                        }
                    },
                    onBack = {
                        homeViewModel.loadDashboard(isRefresh = true)
                        navController.popBackStack()
                    }
                )
            }

            // PEER USER PROFILE
            composable(
                route = SwivlyRoutes.USER_PROFILE,
                arguments = listOf(navArgument("userId") { type = NavType.LongType })
            ) { backStack ->
                val userId = backStack.arguments?.getLong("userId") ?: 0L
                val state by profileViewModel.profileState.collectAsStateWithLifecycle()
                UserProfileScreen(
                    targetUserId = userId,
                    uiState = state,
                    onLoad = { profileViewModel.loadProfile(it) },
                    onBack = { navController.popBackStack() },
                    onEditProfile = { navController.navigate(SwivlyRoutes.EDIT_PROFILE) },
                    onOpenSettings = { navController.navigate(SwivlyRoutes.SETTINGS) },
                    onToggleFollow = { uid, following -> profileViewModel.toggleFollow(uid, following) },
                    onOpenGoalDetail = { id -> navController.navigate(SwivlyRoutes.goalDetail(id)) },
                    onOpenJournalDetail = { id -> navController.navigate(SwivlyRoutes.progressJournal(journalId = id)) }
                )
            }

            // EDIT PROFILE
            composable(SwivlyRoutes.EDIT_PROFILE) {
                val profileState by profileViewModel.profileState.collectAsStateWithLifecycle()
                val editState by profileViewModel.editState.collectAsStateWithLifecycle()
                EditProfileScreen(
                    currentUser = profileState.user,
                    uiState = editState,
                    onInit = { profileViewModel.initEditProfile() },
                    onUploadAvatar = { profileViewModel.uploadAvatar(it) },
                    onSave = { name, uname, bio, priv -> profileViewModel.saveProfile(name, uname, bio, priv) },
                    onSaved = {
                        profileViewModel.loadProfile(null)
                        homeViewModel.loadDashboard(isRefresh = true)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // SETTINGS
            composable(SwivlyRoutes.SETTINGS) {
                val state by profileViewModel.settingsState.collectAsStateWithLifecycle()
                SettingsScreen(
                    uiState = state,
                    updateState = updateUiState,
                    onLoad = { profileViewModel.loadSettings() },
                    onToggleNotifications = { profileViewModel.setNotificationsEnabled(it) },
                    onTogglePrivacy = { profileViewModel.togglePrivacy(it) },
                    onCheckUpdate = onCheckUpdate,
                    onLogout = onLogout,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        if (showFloatingNav) {
            FloatingJellyNavBar(
                currentRoute = currentRoute,
                onTabSelected = { tab ->
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
