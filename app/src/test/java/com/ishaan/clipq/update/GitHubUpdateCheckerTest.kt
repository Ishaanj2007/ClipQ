package com.ishaan.clipq.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateCheckerTest {

    @Test
    fun `isNewerVersion compares semantic versions accurately`() {
        assertTrue(GitHubUpdateChecker.isNewerVersion(latest = "1.1.1", current = "1.0.0"))
        assertTrue(GitHubUpdateChecker.isNewerVersion(latest = "v1.2.0", current = "1.1.1"))
        assertTrue(GitHubUpdateChecker.isNewerVersion(latest = "2.0.0", current = "1.9.9"))
        assertTrue(GitHubUpdateChecker.isNewerVersion(latest = "1.1.10", current = "1.1.2"))

        assertFalse(GitHubUpdateChecker.isNewerVersion(latest = "1.1.1", current = "1.1.1"))
        assertFalse(GitHubUpdateChecker.isNewerVersion(latest = "v1.0.0", current = "1.1.1"))
        assertFalse(GitHubUpdateChecker.isNewerVersion(latest = "1.1.0", current = "1.1.1"))
    }

    @Test
    fun `normalizeVersion strips v prefix and prerelease suffixes`() {
        assertEquals("1.1.1", GitHubUpdateChecker.normalizeVersion("v1.1.1"))
        assertEquals("2.0.0", GitHubUpdateChecker.normalizeVersion("V2.0.0-beta1"))
    }

    @Test
    fun `parseReleaseJson extracts version notes and apk asset`() {
        val json = """
            {
              "tag_name": "v1.1.1",
              "body": "Bug fixes and improvements",
              "html_url": "https://github.com/Ishaanj2007/ClipQ/releases/tag/v1.1.1",
              "assets": [
                {
                  "name": "ClipQ-1.1.1.apk",
                  "browser_download_url": "https://github.com/Ishaanj2007/ClipQ/releases/download/v1.1.1/ClipQ-1.1.1.apk"
                }
              ]
            }
        """.trimIndent()

        val info = GitHubUpdateChecker.parseReleaseJson(json)
        assertNotNull(info)
        assertEquals("1.1.1", info?.versionName)
        assertEquals("Bug fixes and improvements", info?.releaseNotes)
        assertEquals("ClipQ-1.1.1.apk", info?.apkFileName)
        assertEquals(
            "https://github.com/Ishaanj2007/ClipQ/releases/download/v1.1.1/ClipQ-1.1.1.apk",
            info?.apkDownloadUrl
        )
    }
}
