package com.silokusuma.swivly

import com.silokusuma.swivly.data.remote.ApiResponse
import com.silokusuma.swivly.data.remote.GoalDto
import com.silokusuma.swivly.data.remote.NetworkClient
import com.silokusuma.swivly.data.repository.ApiResult
import com.silokusuma.swivly.data.repository.UpdateRepository
import com.silokusuma.swivly.data.repository.safeApiCall
import com.silokusuma.swivly.data.repository.sanitizeUserErrorMessage
import com.silokusuma.swivly.ui.components.SwivlyUiConfig
import com.silokusuma.swivly.ui.navigation.SwivlyRoutes
import com.squareup.moshi.Types
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class SwivlyUnitTest {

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
    fun `network error messages never expose API URL`() = runTest {
        assertEquals("https://swivly.silocihuy.web.id/api/v1/", NetworkClient.BASE_URL)
        assertEquals("X-Swivly-Serial", NetworkClient.HEADER_APP_SERIAL)
        assertEquals("SWVY-04", NetworkClient.APP_SERIAL)

        val ioResult = safeApiCall<Unit> {
            throw IOException("Failed to connect to swivly.silocihuy.web.id/1.2.3.4:443")
        }
        assertTrue(ioResult is ApiResult.Error)
        val ioMsg = (ioResult as ApiResult.Error).message
        assertFalse(ioMsg.contains("silocihuy", ignoreCase = true))
        assertFalse(ioMsg.contains("http", ignoreCase = true))

        val sanitized = sanitizeUserErrorMessage("Unable to resolve host \"https://swivly.silocihuy.web.id/api/v1/auth/login\"")
        assertFalse(sanitized.contains("silocihuy", ignoreCase = true))
        assertFalse(sanitized.contains("http", ignoreCase = true))
    }

    @Test
    fun `lightweight OTA update version comparison and package validation work properly`() {
        assertTrue(UpdateRepository.compareVersions("1.0.1", "1.0") > 0)
        assertTrue(UpdateRepository.compareVersions("1.0.10", "1.0.2") > 0)
        assertEquals(0, UpdateRepository.compareVersions("1.0", "1.0.0"))
        assertTrue(UpdateRepository.compareVersions("v1.1", "1.0.9") > 0)

        assertTrue(
            UpdateRepository.isSupportedJsonPackageUrl(
                "https://swivly.silocihuy.web.id/api/v1/update/packages/patch-1.0.1.json"
            )
        )
        assertFalse(
            UpdateRepository.isSupportedJsonPackageUrl(
                "https://swivly.silocihuy.web.id/api/v1/update/app-release.apk"
            )
        )
        assertFalse(
            UpdateRepository.isSupportedJsonPackageUrl(
                "https://swivly.silocihuy.web.id/api/v1/update/patch.dex"
            )
        )
    }

    @Test
    fun `OTA manifest and borderless toast patch JSON parse cleanly`() {
        val manifestJson = """
            {
              "success": true,
              "message": "OK",
              "data": {
                "latest_version": "1.0.1",
                "target_base_version": "1.0",
                "min_base_version": "1.0",
                "package_name": "patch-1.0.1.json",
                "package_url": "https://swivly.silocihuy.web.id/api/v1/update/packages/patch-1.0.1.json",
                "package_size_bytes": 470,
                "title": "Pembaruan Ringan v1.0.1",
                "release_notes": "Toast tanpa border dengan bayangan lembut."
              }
            }
        """.trimIndent()

        val manifest = UpdateRepository.parseManifestJson(manifestJson)
        assertNotNull(manifest)
        assertEquals("1.0.1", manifest?.latestVersion)
        assertEquals(470L, manifest?.packageSizeBytes)

        val packageJson = """
            {
              "version": "1.0.1",
              "target_base_version": "1.0",
              "ui_patch": {
                "toast_border_enabled": false,
                "toast_shadow_elevation_dp": 16,
                "toast_corner_radius_dp": 50
              }
            }
        """.trimIndent()

        val pkg = UpdateRepository.parsePackageJson(packageJson)
        assertNotNull(pkg)
        assertFalse(pkg?.uiPatch?.toastBorderEnabled ?: true)
        assertEquals(16, pkg?.uiPatch?.toastShadowElevationDp)

        assertFalse(SwivlyUiConfig.config.value.toastBorderEnabled)
        assertEquals(16, SwivlyUiConfig.config.value.toastShadowElevationDp)
    }
}
