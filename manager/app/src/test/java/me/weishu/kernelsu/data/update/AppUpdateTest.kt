package me.weishu.kernelsu.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {

    private fun releaseJson(
        tagName: String = "v3.3.2-corexsu_32768",
        name: String = "CoreXSU v3.3.2",
        body: String = "  Changes in this release  ",
        updatedAt: String = "2027-01-02T03:04:05Z",
        assets: String = """
            [
              {
                "name": "CoreXSU_v3.3.2-corexsu_32768-debug.apk",
                "browser_download_url": "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu_32768/CoreXSU_v3.3.2-corexsu_32768-debug.apk",
                "updated_at": "2027-01-02T03:04:05Z"
              }
            ]
        """.trimIndent(),
    ): String = """
        {
          "tag_name": "$tagName",
          "name": "$name",
          "body": "$body",
          "updated_at": "$updatedAt",
          "assets": $assets
        }
    """.trimIndent()

    @Test
    fun parsesReleaseAndPicksApkAsset() {
        val info = AppUpdateChecker.parse(releaseJson())
        assertNotNull(info)
        info!!
        assertEquals("v3.3.2-corexsu_32768", info.versionName)
        assertEquals(32768, info.versionCode)
        assertEquals(
            "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu_32768/CoreXSU_v3.3.2-corexsu_32768-debug.apk",
            info.downloadUrl,
        )
        assertEquals("Changes in this release", info.changelog)
        assertEquals(1_798_859_045_000L, info.updatedAtMillis)
    }

    @Test
    fun prefersCoreXsuPrefixedAsset() {
        val assets = """
            [
              {
                "name": "other-v3.3.2-corexsu_32768.apk",
                "browser_download_url": "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu_32768/other.apk",
                "updated_at": "2027-01-02T03:04:05Z"
              },
              {
                "name": "corexsu_v3.3.2-corexsu_32768-debug.apk",
                "browser_download_url": "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu_32768/corexsu-debug.apk",
                "updated_at": "2027-01-02T03:04:05Z"
              }
            ]
        """.trimIndent()
        val info = AppUpdateChecker.parse(releaseJson(assets = assets))
        assertNotNull(info)
        assertEquals("corexsu-debug.apk", info!!.downloadUrl.substringAfterLast('/'))
    }

    @Test
    fun ignoresNonApkAndNonCoreXsuAssets() {
        val assets = """
            [
              {
                "name": "CoreXSU-v3.3.2-corexsu_32768.tar.gz",
                "browser_download_url": "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu_32768/CoreXSU.tar.gz",
                "updated_at": "2027-01-02T03:04:05Z"
              },
              {
                "name": "OtherApp-v3.3.2_32768.apk",
                "browser_download_url": "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu_32768/OtherApp.apk",
                "updated_at": "2027-01-02T03:04:05Z"
              }
            ]
        """.trimIndent()
        assertNull(AppUpdateChecker.parse(releaseJson(assets = assets)))
    }

    @Test
    fun rejectsDownloadUrlsOutsideAwilernCoreXsu() {
        val badUrls = listOf(
            "https://github.com/other/CoreXSU/releases/download/v3.3.2-corexsu_32768/CoreXSU.apk",
            "https://github.com/Awilern/Other/releases/download/v3.3.2-corexsu_32768/CoreXSU.apk",
            "https://github.com/Awilern/CoreXSU/archive/refs/tags/v3.3.2-corexsu_32768/CoreXSU.apk",
            "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu_32768/../../evil/CoreXSU.apk",
            "https://objects.githubusercontent.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu_32768/CoreXSU.apk",
            "http://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu_32768/CoreXSU.apk",
            "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu_32768/CoreXSU.apk?x=1",
            "not a url",
        )
        for (url in badUrls) {
            val assets = """
                [
                  {
                    "name": "CoreXSU.apk",
                    "browser_download_url": "$url",
                    "updated_at": "2027-01-02T03:04:05Z"
                  }
                ]
            """.trimIndent()
            assertNull("expected rejection of $url", AppUpdateChecker.parse(releaseJson(assets = assets)))
        }
    }

    @Test
    fun returnsNullOnMalformedJson() {
        assertNull(AppUpdateChecker.parse(""))
        assertNull(AppUpdateChecker.parse("not json"))
        assertNull(AppUpdateChecker.parse("[]"))
        assertNull(AppUpdateChecker.parse("{}"))
        assertNull(AppUpdateChecker.parse("""{"assets": "nope"}"""))
        assertNull(AppUpdateChecker.parse("""{"assets": []}"""))
    }

    @Test
    fun comparesVersionCodes() {
        val newer = info(versionCode = 32768, updatedAtMillis = 1_000L)
        assertTrue(AppUpdateChecker.isUpdateAvailable(32767L, 10_000L, newer))

        val older = info(versionCode = 32766, updatedAtMillis = 9_999_999_999L)
        assertFalse(AppUpdateChecker.isUpdateAvailable(32767L, 10_000L, older))
    }

    @Test
    fun sameVersionCodeUsesUpdatedAt() {
        val currentCode = 32767L
        val installedAt = 1_000_000L

        val newer = info(versionCode = 32767, updatedAtMillis = installedAt + 1)
        assertTrue(AppUpdateChecker.isUpdateAvailable(currentCode, installedAt, newer))

        val older = info(versionCode = 32767, updatedAtMillis = installedAt - 1)
        assertFalse(AppUpdateChecker.isUpdateAvailable(currentCode, installedAt, older))

        val same = info(versionCode = 32767, updatedAtMillis = installedAt)
        assertFalse(AppUpdateChecker.isUpdateAvailable(currentCode, installedAt, same))
    }

    @Test
    fun missingVersionCodeFallsBackToUpdatedAt() {
        val installedAt = 1_000_000L

        val newer = info(versionCode = 0, updatedAtMillis = installedAt + 1)
        assertTrue(AppUpdateChecker.isUpdateAvailable(32767L, installedAt, newer))

        val older = info(versionCode = 0, updatedAtMillis = installedAt - 1)
        assertFalse(AppUpdateChecker.isUpdateAvailable(32767L, installedAt, older))

        val unknown = info(versionCode = 0, updatedAtMillis = 0L)
        assertFalse(AppUpdateChecker.isUpdateAvailable(32767L, installedAt, unknown))
    }

    @Test
    fun parsesBuildNumberWithoutConfusingVersionParts() {
        val info = AppUpdateChecker.parse(releaseJson(tagName = "v3.3.2-corexsu_32768", name = ""))
        assertNotNull(info)
        assertEquals(32768, info!!.versionCode)

        // Asset name carries the build number when the tag has none.
        val assets = """
            [
              {
                "name": "CoreXSU_v3.3.2-corexsu_32768-debug.apk",
                "browser_download_url": "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu/CoreXSU.apk",
                "updated_at": "2027-01-02T03:04:05Z"
              }
            ]
        """.trimIndent()
        val fromAsset = AppUpdateChecker.parse(
            releaseJson(tagName = "v3.3.2", name = "CoreXSU v3.3.2", assets = assets),
        )
        assertNotNull(fromAsset)
        assertEquals(32768, fromAsset!!.versionCode)
    }

    @Test
    fun unparseableBuildNumberBecomesZero() {
        val assets = """
            [
              {
                "name": "CoreXSU-debug.apk",
                "browser_download_url": "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2/CoreXSU-debug.apk",
                "updated_at": "2027-01-02T03:04:05Z"
              }
            ]
        """.trimIndent()
        val info = AppUpdateChecker.parse(releaseJson(tagName = "v3.3.2", name = "CoreXSU v3.3.2", assets = assets))
        assertNotNull(info)
        assertEquals(0, info!!.versionCode)
        // `v3.3.2` must not be mistaken for a build number such as 3 or 332.
        assertEquals("v3.3.2", info.versionName)
    }

    @Test
    fun versionNameFallsBackToNameThenAssetName() {
        val assets = """
            [
              {
                "name": "CoreXSU_v3.3.2-corexsu_32768-debug.apk",
                "browser_download_url": "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu_32768/CoreXSU-debug.apk",
                "updated_at": "2027-01-02T03:04:05Z"
              }
            ]
        """.trimIndent()
        val fromName = AppUpdateChecker.parse(releaseJson(tagName = "", name = "CoreXSU 3.3.2", assets = assets))
        assertNotNull(fromName)
        assertEquals("CoreXSU 3.3.2", fromName!!.versionName)

        val fromAsset = AppUpdateChecker.parse(releaseJson(tagName = "", name = "", assets = assets))
        assertNotNull(fromAsset)
        assertEquals("CoreXSU_v3.3.2-corexsu_32768-debug.apk", fromAsset!!.versionName)
    }

    @Test
    fun updatedAtUsesLaterOfAssetAndReleaseTimestamps() {
        val assets = """
            [
              {
                "name": "CoreXSU-debug.apk",
                "browser_download_url": "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2/CoreXSU-debug.apk",
                "updated_at": "2027-01-02T03:04:05Z"
              }
            ]
        """.trimIndent()
        val assetLater = AppUpdateChecker.parse(
            releaseJson(updatedAt = "2027-01-01T00:00:00Z", assets = assets),
        )
        assertNotNull(assetLater)
        assertEquals(1_798_859_045_000L, assetLater!!.updatedAtMillis)

        val releaseLater = AppUpdateChecker.parse(
            releaseJson(updatedAt = "2027-01-03T00:00:00Z", assets = assets),
        )
        assertNotNull(releaseLater)
        assertTrue(releaseLater!!.updatedAtMillis > assetLater.updatedAtMillis)

        val malformed = AppUpdateChecker.parse(
            releaseJson(updatedAt = "not-a-date", assets = assets.replace("2027-01-02T03:04:05Z", "bad")),
        )
        assertNotNull(malformed)
        assertEquals(0L, malformed!!.updatedAtMillis)
    }

    private fun info(versionCode: Int, updatedAtMillis: Long) = AppUpdateInfo(
        versionName = "v3.3.2-corexsu",
        versionCode = versionCode,
        downloadUrl = "https://github.com/Awilern/CoreXSU/releases/download/v3.3.2-corexsu_32768/CoreXSU.apk",
        changelog = "",
        updatedAtMillis = updatedAtMillis,
    )
}
