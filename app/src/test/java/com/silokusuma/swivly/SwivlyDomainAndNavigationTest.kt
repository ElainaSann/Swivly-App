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
import androidx.test.core.app.ApplicationProvider
import com.silokusuma.swivly.data.local.SessionManager
import com.silokusuma.swivly.data.remote.AuthInterceptor
import com.silokusuma.swivly.data.remote.NetworkClient
import com.silokusuma.swivly.ui.components.FloatingJellyNavBar
import com.silokusuma.swivly.ui.components.SwivlyEmptyState
import com.silokusuma.swivly.ui.components.SwivlyErrorState
import com.silokusuma.swivly.ui.components.SwivlyToastHost
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.components.SwivlyUpdateDialog
import com.silokusuma.swivly.ui.navigation.SwivlyRoutes
import com.silokusuma.swivly.ui.screens.auth.AuthScreen
import com.silokusuma.swivly.ui.theme.SwivlyTheme
import com.silokusuma.swivly.ui.viewmodel.AuthUiState
import com.silokusuma.swivly.ui.viewmodel.UpdateUiState
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class SwivlyDomainAndNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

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
    fun `update dialog displays version transition and triggers apply callback`() {
        var applied = false
        composeRule.setContent {
            SwivlyTheme {
                SwivlyUpdateDialog(
                    uiState = UpdateUiState(
                        baseVersion = "1.0",
                        currentVersion = "1.0",
                        latestVersion = "1.0.1",
                        targetBaseVersion = "1.0",
                        updateAvailable = true,
                        title = "Pembaruan Ringan v1.0.1",
                        releaseNotes = "Notifikasi toast tanpa border dengan bayangan lembut.",
                        packageSizeBytes = 470
                    ),
                    onApplyUpdate = { applied = true },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ota_update_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Versi v1.0 → v1.0.1").assertIsDisplayed()
        composeRule.onNodeWithTag("ota_apply_update_button").performClick()
        assertTrue(applied)
    }

    @Test
    fun `empty state renders custom illustration for all empty data views`() {
        composeRule.setContent {
            SwivlyTheme {
                SwivlyEmptyState(
                    title = "Belum ada kelompok belajar",
                    subtitle = "Buat kelompok baru atau gabung dengan kode undangan."
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("empty_state_illustration").assertIsDisplayed()
        composeRule.onNodeWithText("Belum ada kelompok belajar").assertIsDisplayed()
    }

    @Test
    fun `error state renders custom illustration and triggers retry`() {
        var retried = false
        composeRule.setContent {
            SwivlyTheme {
                SwivlyErrorState(
                    message = "Koneksi gagal. Periksa internet Anda dan coba lagi.",
                    onRetry = { retried = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("error_state_illustration").assertIsDisplayed()
        composeRule.onNodeWithText("Koneksi gagal. Periksa internet Anda dan coba lagi.").assertIsDisplayed()
        composeRule.onNodeWithTag("retry_button").performClick()
        assertTrue(retried)
    }

    @Test
    fun `auth interceptor attaches app serial SWVY-04 to every API request`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val interceptor = AuthInterceptor(SessionManager(context))
        var capturedSerial: String? = null

        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor { chain ->
                capturedSerial = chain.request().header(NetworkClient.HEADER_APP_SERIAL)
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        client.newCall(
            Request.Builder().url("https://swivly.silocihuy.web.id/api/v1/auth/login").build()
        ).execute().close()
        assertEquals("SWVY-04", capturedSerial)

        capturedSerial = null
        client.newCall(
            Request.Builder().url("https://swivly.silocihuy.web.id/api/v1/update/version.txt").build()
        ).execute().close()
        assertEquals("SWVY-04", capturedSerial)
    }
}
