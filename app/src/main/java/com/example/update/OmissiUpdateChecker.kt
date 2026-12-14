package com.example.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val releaseUrl: String,
    val notes: String,
)

sealed interface AppUpdateStatus {
    data object Idle : AppUpdateStatus
    data object Checking : AppUpdateStatus
    data object UpToDate : AppUpdateStatus
    data class UpdateAvailable(val info: AppUpdateInfo) : AppUpdateStatus
    data class Error(val message: String) : AppUpdateStatus
}

interface AppUpdateChecker {
    suspend fun fetchLatestUpdate(): Result<AppUpdateInfo?>
}

class GitHubReleaseUpdateChecker(
    private val manifestUrl: String = DEFAULT_MANIFEST_URL,
    private val fallbackReleasePageUrl: String = DEFAULT_RELEASE_PAGE_URL,
) : AppUpdateChecker {

    override suspend fun fetchLatestUpdate(): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(manifestUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                val code = connection.responseCode
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    return@runCatching null
                }
                if (code !in 200..299) {
                    error("HTTP $code")
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                parseManifestJson(body, fallbackReleasePageUrl)
            } finally {
                connection.disconnect()
            }
        }
    }

    companion object {
        const val DEFAULT_RELEASE_PAGE_URL =
            "https://github.com/lacinakone1525-netizen/OMISS/releases/tag/latest-apk"
        const val DEFAULT_APK_URL =
            "https://github.com/lacinakone1525-netizen/OMISS/releases/download/latest-apk/OMISSI.apk"
        const val DEFAULT_MANIFEST_URL =
            "https://github.com/lacinakone1525-netizen/OMISS/releases/download/latest-apk/version.json"

        internal fun parseManifestJson(
            rawJson: String,
            fallbackReleaseUrl: String = DEFAULT_RELEASE_PAGE_URL,
        ): AppUpdateInfo? {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) return null
            val obj = JSONObject(trimmed)
            val versionCode = obj.optInt("versionCode", -1)
            val versionName = obj.optString("versionName", "").trim()
            if (versionCode <= 0 || versionName.isEmpty()) return null
            val apkUrl = obj.optString("apkUrl", DEFAULT_APK_URL).trim()
                .takeIf { it.startsWith("https://") } ?: DEFAULT_APK_URL
            val releaseUrl = obj.optString("releaseUrl", fallbackReleaseUrl).trim()
                .takeIf { it.startsWith("https://") } ?: fallbackReleaseUrl
            val notes = obj.optString("notes", "").trim()
            return AppUpdateInfo(
                versionCode = versionCode,
                versionName = versionName,
                apkUrl = apkUrl,
                releaseUrl = releaseUrl,
                notes = notes,
            )
        }
    }
}
