package com.musx.player.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppUpdaterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun versionComparisonHandlesPrefixesAndPreReleases() {
        assertTrue(isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(isNewerVersion("1.2.0", "1.1.9"))
        assertTrue(isNewerVersion("1.2.0", "1.2.0-beta1"))
        assertTrue(isNewerVersion("1.2.0-rc2", "1.2.0-rc1"))
        assertTrue(isNewerVersion("1.0.1", "1.0.0.debug"))

        assertFalse(isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(isNewerVersion("1.0.0-beta1", "1.0.0"))
        assertFalse(isNewerVersion("0.9.9", "1.0.0"))
    }

    @Test
    fun parseReleasePrefersUniversalReleaseApkAndExtractsSha256() {
        val sampleJson = """
            {
              "tag_name": "v1.2.0",
              "draft": false,
              "prerelease": false,
              "body": "Fixes and improvements\nSHA-256: aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
              "assets": [
                {
                  "name": "app-debug.apk",
                  "size": 1000,
                  "browser_download_url": "https://github.com/JustaThinker/Musx/releases/download/v1.2.0/app-debug.apk"
                },
                {
                  "name": "Musx.apk",
                  "size": 2048,
                  "digest": "sha256:bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                  "browser_download_url": "https://github.com/JustaThinker/Musx/releases/download/v1.2.0/Musx.apk"
                }
              ]
            }
        """.trimIndent()

        val info = parseLatestReleaseJson(sampleJson)
        assertNotNull(info)
        assertEquals("1.2.0", info?.version)
        assertEquals("v1.2.0", info?.tag)
        assertEquals("https://github.com/JustaThinker/Musx/releases/download/v1.2.0/Musx.apk", info?.apkUrl)
        assertEquals(2048L, info?.sizeBytes)
        assertEquals("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", info?.expectedSha256)
    }

    @Test
    fun parseReleaseRejectsUntrustedDownloadHostsAndDrafts() {
        val untrustedJson = """
            {
              "tag_name": "v2.0.0",
              "draft": false,
              "prerelease": false,
              "body": "Bad host",
              "assets": [
                {
                  "name": "Musx.apk",
                  "size": 1234,
                  "browser_download_url": "https://evil.example.com/Musx.apk"
                }
              ]
            }
        """.trimIndent()
        assertNull(parseLatestReleaseJson(untrustedJson))

        val draftJson = """
            {
              "tag_name": "v2.0.0",
              "draft": true,
              "assets": [
                {
                  "name": "Musx.apk",
                  "size": 1234,
                  "browser_download_url": "https://github.com/JustaThinker/Musx/releases/download/v2.0.0/Musx.apk"
                }
              ]
            }
        """.trimIndent()
        assertNull(parseLatestReleaseJson(draftJson))
        assertFalse(isAllowedUpdateDownloadUrl("http://github.com/JustaThinker/Musx/releases/download/v2.0.0/Musx.apk"))
        assertTrue(isAllowedUpdateDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset/Musx.apk"))
    }

    @Test
    fun verifyDownloadedApkChecksMagicHeaderSizeAndDigest() {
        val validApk = tempFolder.newFile("valid.apk")
        val payload = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 1, 2, 3, 4)
        validApk.writeBytes(payload)
        val sha = computeFileSha256(validApk)
        assertNotNull(sha)

        assertTrue(verifyDownloadedApk(validApk, payload.size.toLong(), sha))
        assertFalse(verifyDownloadedApk(validApk, payload.size.toLong() + 1L, sha))
        assertFalse(verifyDownloadedApk(validApk, payload.size.toLong(), "0".repeat(64)))

        val htmlError = tempFolder.newFile("error.apk")
        htmlError.writeText("<html>502 Bad Gateway</html>")
        assertFalse(verifyDownloadedApk(htmlError, 0L, null))
    }
}
