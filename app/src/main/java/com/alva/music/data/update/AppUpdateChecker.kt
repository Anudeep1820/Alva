package com.alva.music.data.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class AppUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val title: String,
    val releaseNotes: String,
    val downloadUrl: String
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

/**
 * Checks GitHub Releases (Anudeep1820/Alva) for newer app versions.
 * Only reports an update when the latest release version is strictly newer than the installed version.
 */
object AppUpdateChecker {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/Anudeep1820/Alva/releases/latest"
    private const val RELEASES_PAGE =
        "https://github.com/Anudeep1820/Alva/releases/latest"

    fun getInstalledVersion(context: Context): String {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName?.takeIf { it.isNotBlank() } ?: "1.0.0"
        }.getOrDefault("1.0.0")
    }

    suspend fun checkForUpdate(
        context: Context,
        okHttpClient: OkHttpClient
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVersion = getInstalledVersion(context)
        runCatching {
            val request = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Alva/$currentVersion (Android)")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Error("HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)
                val tag = json.optString("tag_name").trim()
                val latestVersion = normalizeVersion(tag)
                if (latestVersion.isBlank() || !isNewerVersion(latestVersion, currentVersion)) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersion)
                }

                val assets = json.optJSONArray("assets")
                var apkUrl = ""
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val url = asset.optString("browser_download_url")
                        if (url.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = url
                            break
                        }
                    }
                }
                val finalUrl = apkUrl.ifBlank {
                    json.optString("html_url").ifBlank { RELEASES_PAGE }
                }

                UpdateCheckResult.UpdateAvailable(
                    AppUpdateInfo(
                        latestVersion = latestVersion,
                        currentVersion = currentVersion,
                        title = json.optString("name").ifBlank { "Alva v$latestVersion" },
                        releaseNotes = json.optString("body").trim(),
                        downloadUrl = finalUrl
                    )
                )
            }
        }.getOrElse { err ->
            UpdateCheckResult.Error(err.localizedMessage ?: "Network error")
        }
    }

    internal fun normalizeVersion(raw: String): String =
        raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()

    internal fun isNewerVersion(remote: String, local: String): Boolean {
        val rParts = normalizeVersion(remote).split('.').map { it.toIntOrNull() ?: 0 }
        val lParts = normalizeVersion(local).split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }
}
