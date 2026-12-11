package com.silokusuma.swivly

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.silokusuma.swivly.data.remote.ApiResponse
import com.silokusuma.swivly.data.remote.GoalDto
import com.silokusuma.swivly.data.remote.NetworkClient
import com.silokusuma.swivly.data.repository.ApiResult
import com.silokusuma.swivly.data.repository.safeApiCall
import com.silokusuma.swivly.data.repository.sanitizeUserErrorMessage
import com.silokusuma.swivly.ui.components.FloatingJellyNavBar
import com.silokusuma.swivly.ui.components.SwivlyToastHost
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.navigation.SwivlyRoutes
import com.silokusuma.swivly.ui.screens.auth.AuthScreen
import com.silokusuma.swivly.ui.theme.SwivlyTheme
import com.silokusuma.swivly.ui.viewmodel.AuthUiState
import com.squareup.moshi.Types
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class SwivlyDomainAndNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `route helpers build expected destinations`() {
        assertEquals("goal_detail/42", SwivlyRoutes.goalDetail(42))
        assertEquals("create_goal?groupId=7", SwivlyRoutes.createGoal(7))
        assertEquals("create_goal", SwivlyRoutes.createGoal(null))
        assertEquals("group_detail/9", SwivlyRoutes.groupDetail(9))
        assertEquals("challenge_detail/15", SwivlyRoutes.challengeDetail(15))
        assertEquals("user_profile/3", SwivlyRoutes.userProfile(3))
        assertEquals("progress_journal?journalId=5&goalId=2", SwivlyRoutes.progressJournal(5, 2))
    }

    @Test
    fun `moshi parses PHP API goal response cleanly`() {
        val json = """
            {
              "success": true,
              "message": "Goal berhasil dibuat",
              "data": {
                "id": 10,
                "user_id": 1,
                "title": "Belajar Python 30 Hari",
                "category": "Programming",
                "priority": "high",
                "target_progress": 30.0,
                "current_progress": 15.0,
                "progress_percent": 50.0,
                "unit": "hari",
                "status": "active",
                "visibility": "public"
              }
            }
        """.trimIndent()

        val type = Types.newParameterizedType(ApiResponse::class.java, GoalDto::class.java)
        val adapter = NetworkClient.moshi.adapter<ApiResponse<GoalDto>>(type)
        val parsed = adapter.fromJson(json)

        assertTrue(parsed?.success == true)
        assertEquals("Belajar Python 30 Hari", parsed?.data?.title)
        assertEquals(50.0, parsed?.data?.progressPercent ?: 0.0, 0.01)
    }

    @Test
    fun `floating jelly navigation renders all 5 tabs and responds to clicks`() {
        var clickedRoute: String? = null
        composeRule.setContent {
            SwivlyTheme {
                FloatingJellyNavBar(
                    currentRoute = SwivlyRoutes.HOME,
                    onTabSelected = { clickedRoute = it.route }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_tab_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_explore").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_create").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_groups").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_profile").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_groups").performClick()
        assertEquals(SwivlyRoutes.GROUPS, clickedRoute)
    }

    @Test
    fun `auth screen switches between Sign In and Sign Up pills and shows toast on validation error`() {
        SwivlyToastManager.dismiss()
        composeRule.setContent {
            SwivlyTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    AuthScreen(
                        uiState = AuthUiState(
                            fieldErrors = mapOf("identifier" to "Email atau username wajib diisi.")
                        ),
                        onLogin = { _, _ -> },
                        onRegister = { _, _, _, _ -> },
                        onNavigateForgotPassword = {},
                        onClearMessages = {}
                    )
                    SwivlyToastHost(modifier = Modifier.align(Alignment.TopCenter))
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("auth_tab_sign_in").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_tab_sign_up").assertIsDisplayed()
        composeRule.onNodeWithTag("login_submit_button").assertIsDisplayed()
        composeRule.onNodeWithTag("swivly_toast_pill").assertIsDisplayed()
        composeRule.onNodeWithText("Email atau username wajib diisi.").assertIsDisplayed()

        composeRule.onNodeWithTag("auth_tab_sign_up").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("register_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("register_submit_button").assertIsDisplayed()
    }

    @Test
    fun `auth screen displays spinning loading overlay during sign in or sign up`() {
        composeRule.setContent {
            SwivlyTheme {
                AuthScreen(
                    uiState = AuthUiState(isLoading = true),
                    onLogin = { _, _ -> },
                    onRegister = { _, _, _, _ -> },
                    onNavigateForgotPassword = {},
                    onClearMessages = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_loading_overlay").assertIsDisplayed()
    }

    @Test
    fun `network error messages never expose API URL`() = runTest {
        val ioResult = safeApiCall<Unit> {
            throw IOException("Failed to connect to api.orcanity.com/1.2.3.4:443")
        }
        assertTrue(ioResult is ApiResult.Error)
        val ioMsg = (ioResult as ApiResult.Error).message
        assertFalse(ioMsg.contains("orcanity", ignoreCase = true))
        assertFalse(ioMsg.contains("http", ignoreCase = true))

        val sanitized = sanitizeUserErrorMessage("Unable to resolve host \"https://api.orcanity.com/v1/auth/login\"")
        assertFalse(sanitized.contains("orcanity", ignoreCase = true))
        assertFalse(sanitized.contains("http", ignoreCase = true))
    }
}
