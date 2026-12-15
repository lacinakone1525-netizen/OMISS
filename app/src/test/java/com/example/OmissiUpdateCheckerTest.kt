package com.example

import com.example.update.GitHubReleaseUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OmissiUpdateCheckerTest {

    @Test
    fun `parseManifestJson parses valid manifest with https urls`() {
        val json = """
            {
              "versionCode": 14,
              "versionName": "1.0.14",
              "apkUrl": "https://github.com/lacinakone1525-netizen/OMISS/releases/download/latest-apk/OMISSI.apk",
              "releaseUrl": "https://github.com/lacinakone1525-netizen/OMISS/releases/tag/latest-apk",
              "notes": "Build CI #14"
            }
        """.trimIndent()

        val parsed = GitHubReleaseUpdateChecker.parseManifestJson(json)
        assertNotNull(parsed)
        assertEquals(14, parsed?.versionCode)
        assertEquals("1.0.14", parsed?.versionName)
        assertEquals(GitHubReleaseUpdateChecker.DEFAULT_APK_URL, parsed?.apkUrl)
        assertEquals(GitHubReleaseUpdateChecker.DEFAULT_RELEASE_PAGE_URL, parsed?.releaseUrl)
        assertEquals("Build CI #14", parsed?.notes)
    }

    @Test
    fun `parseManifestJson rejects blank or invalid versionCode and falls back on non-https urls`() {
        assertNull(GitHubReleaseUpdateChecker.parseManifestJson("   "))
        assertNull(GitHubReleaseUpdateChecker.parseManifestJson("""{"versionCode":0,"versionName":"1.0"}"""))
        assertNull(GitHubReleaseUpdateChecker.parseManifestJson("""{"versionCode":3,"versionName":""}"""))

        val fallback = GitHubReleaseUpdateChecker.parseManifestJson(
            """{"versionCode":4,"versionName":"1.0.4","apkUrl":"http://insecure.example/a.apk","releaseUrl":"javascript:alert(1)"}""",
        )
        assertNotNull(fallback)
        assertEquals(GitHubReleaseUpdateChecker.DEFAULT_APK_URL, fallback?.apkUrl)
        assertEquals(GitHubReleaseUpdateChecker.DEFAULT_RELEASE_PAGE_URL, fallback?.releaseUrl)
    }

    @Test
    fun `readInstalledPackageIdentity exposes package name and formatted sha256 fingerprint`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val identity = com.example.update.readInstalledPackageIdentity(context)
        assertEquals(context.packageName, identity.packageName)
        val formatted = com.example.update.formatSha256Short(byteArrayOf(1, 2, 3, 4))
        assertEquals(23, formatted.length)
    }
}
