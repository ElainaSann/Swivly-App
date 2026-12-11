package com.silokusuma.swivly.data.repository

import com.example.BuildConfig
import com.silokusuma.swivly.data.local.SessionManager
import com.silokusuma.swivly.data.remote.ApiResponse
import com.silokusuma.swivly.data.remote.NetworkClient
import com.silokusuma.swivly.data.remote.SwivlyApiService
import com.silokusuma.swivly.data.remote.UpdateManifestDto
import com.silokusuma.swivly.data.remote.UpdatePackageDto
import com.silokusuma.swivly.ui.components.SwivlyUiConfig
import com.silokusuma.swivly.ui.components.SwivlyUiPatchConfig
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.first
import retrofit2.HttpException
import java.io.IOException

data class UpdateCheckResult(
    val baseVersion: String,
    val currentVersion: String,
    val latestVersion: String,
    val targetBaseVersion: String,
    val updateAvailable: Boolean,
    val forceUpdate: Boolean,
    val title: String,
    val releaseNotes: String,
    val packageUrl: String,
    val packageSizeBytes: Long
)

class UpdateRepository(
    private val api: SwivlyApiService,
    private val sessionManager: SessionManager
) {

    companion object {
        fun compareVersions(remote: String, current: String): Int {
            val remoteParts = normalizeVersionParts(remote)
            val currentParts = normalizeVersionParts(current)
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r.compareTo(c)
            }
            return 0
        }

        private fun normalizeVersionParts(raw: String): List<Int> {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            if (cleaned.isBlank()) return listOf(0)
            return cleaned.split(".")
                .map { segment -> segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        }

        fun isSupportedJsonPackageUrl(rawUrl: String): Boolean {
            val trimmed = rawUrl.trim()
            if (trimmed.isBlank()) return false
            val lower = trimmed.lowercase()
            if (!lower.endsWith(".json")) return false
            val forbiddenExtensions = listOf(".apk", ".dex", ".jar", ".so", ".zip")
            if (forbiddenExtensions.any { lower.contains(it) }) return false
            return lower.startsWith("https://swivly.silocihuy.web.id/api/v1/") ||
                lower.startsWith("update/")
        }

        fun resolvePackageUrl(rawUrl: String, packageName: String): String {
            val trimmed = rawUrl.trim()
            if (trimmed.isNotBlank()) return trimmed
            if (packageName.isNotBlank()) return "update/packages/${packageName.trim()}"
            return ""
        }

        fun parseManifestJson(rawJson: String): UpdateManifestDto? {
            val wrappedType = Types.newParameterizedType(ApiResponse::class.java, UpdateManifestDto::class.java)
            val wrapped = runCatching {
                NetworkClient.moshi.adapter<ApiResponse<UpdateManifestDto>>(wrappedType).fromJson(rawJson)
            }.getOrNull()
            if (wrapped?.success == true && wrapped.data != null) {
                return wrapped.data
            }
            return runCatching {
                NetworkClient.moshi.adapter(UpdateManifestDto::class.java).fromJson(rawJson)
            }.getOrNull()
        }

        fun parsePackageJson(rawJson: String): UpdatePackageDto? {
            val wrappedType = Types.newParameterizedType(ApiResponse::class.java, UpdatePackageDto::class.java)
            val wrapped = runCatching {
                NetworkClient.moshi.adapter<ApiResponse<UpdatePackageDto>>(wrappedType).fromJson(rawJson)
            }.getOrNull()
            if (wrapped?.success == true && wrapped.data != null) {
                return wrapped.data
            }
            return runCatching {
                NetworkClient.moshi.adapter(UpdatePackageDto::class.java).fromJson(rawJson)
            }.getOrNull()
        }
    }

    suspend fun syncStoredUiPatch(): String {
        val storedPatch = sessionManager.installedUiPatchFlow.first()
        SwivlyUiConfig.apply(
            toastBorderEnabled = storedPatch.toastBorderEnabled,
            toastShadowElevationDp = storedPatch.toastShadowElevationDp,
            toastCornerRadiusDp = storedPatch.toastCornerRadiusDp
        )
        return getEffectiveVersion()
    }

    suspend fun getEffectiveVersion(): String {
        val base = BuildConfig.VERSION_NAME
        val patched = sessionManager.installedPatchVersionFlow.first()?.trim().orEmpty()
        return if (patched.isNotBlank() && compareVersions(patched, base) >= 0) patched else base
    }

    suspend fun checkForUpdate(): ApiResult<UpdateCheckResult> {
        return try {
            val baseVersion = BuildConfig.VERSION_NAME
            val currentVersion = getEffectiveVersion()

            val versionTxt = runCatching {
                api.getUpdateVersionText().string().trim()
            }.getOrDefault("")

            val manifestRaw = api.getUpdateManifestRaw().string()
            val manifest = parseManifestJson(manifestRaw)
                ?: return ApiResult.Error("Format informasi pembaruan tidak valid.")

            val latestVersion = when {
                versionTxt.isNotBlank() && compareVersions(versionTxt, manifest.latestVersion) >= 0 -> versionTxt
                manifest.latestVersion.isNotBlank() -> manifest.latestVersion
                else -> currentVersion
            }

            val compatibleBase = compareVersions(baseVersion, manifest.minBaseVersion) >= 0
            val packageUrl = resolvePackageUrl(manifest.packageUrl, manifest.packageName)
            val hasNewerVersion = compareVersions(latestVersion, currentVersion) > 0 &&
                compatibleBase &&
                isSupportedJsonPackageUrl(packageUrl)

            ApiResult.Success(
                UpdateCheckResult(
                    baseVersion = baseVersion,
                    currentVersion = currentVersion,
                    latestVersion = latestVersion,
                    targetBaseVersion = manifest.targetBaseVersion.ifBlank { baseVersion },
                    updateAvailable = hasNewerVersion,
                    forceUpdate = manifest.forceUpdate,
                    title = manifest.title.ifBlank { "Pembaruan Ringan v$latestVersion" },
                    releaseNotes = manifest.releaseNotes.ifBlank {
                        "Pembaruan paket konfigurasi ringan tersedia untuk SWIVLY."
                    },
                    packageUrl = packageUrl,
                    packageSizeBytes = manifest.packageSizeBytes
                )
            )
        } catch (_: HttpException) {
            ApiResult.Error("Gagal memeriksa pembaruan dari server.")
        } catch (_: IOException) {
            ApiResult.Error("Koneksi gagal. Periksa internet Anda dan coba lagi.")
        } catch (e: Exception) {
            ApiResult.Error(sanitizeUserErrorMessage(e.localizedMessage))
        }
    }

    suspend fun downloadAndApplyPackage(
        packageUrl: String,
        fallbackVersion: String
    ): ApiResult<UpdatePackageDto> {
        if (!isSupportedJsonPackageUrl(packageUrl)) {
            return ApiResult.Error("Paket pembaruan tidak valid.")
        }
        return try {
            val rawPackage = api.downloadUpdatePackageRaw(packageUrl).string()
            val pkg = parsePackageJson(rawPackage)
                ?: return ApiResult.Error("Gagal membaca paket pembaruan.")

            val targetVersion = pkg.version.ifBlank { fallbackVersion }
            val uiConfig = SwivlyUiPatchConfig(
                toastBorderEnabled = pkg.uiPatch.toastBorderEnabled,
                toastShadowElevationDp = pkg.uiPatch.toastShadowElevationDp,
                toastCornerRadiusDp = pkg.uiPatch.toastCornerRadiusDp
            )

            sessionManager.saveAppliedUpdatePatch(targetVersion, uiConfig)
            SwivlyUiConfig.apply(
                toastBorderEnabled = uiConfig.toastBorderEnabled,
                toastShadowElevationDp = uiConfig.toastShadowElevationDp,
                toastCornerRadiusDp = uiConfig.toastCornerRadiusDp
            )

            ApiResult.Success(pkg, "Berhasil memperbarui ke versi $targetVersion.")
        } catch (_: HttpException) {
            ApiResult.Error("Gagal mengunduh paket pembaruan.")
        } catch (_: IOException) {
            ApiResult.Error("Koneksi gagal. Periksa internet Anda dan coba lagi.")
        } catch (e: Exception) {
            ApiResult.Error(sanitizeUserErrorMessage(e.localizedMessage))
        }
    }
}
