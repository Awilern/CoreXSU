package me.weishu.kernelsu.data.update

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import me.weishu.kernelsu.core.net.readBody
import me.weishu.kernelsu.data.registry.RegistryUrls
import me.weishu.kernelsu.ksuApp
import okhttp3.Request
import java.net.URI
import java.time.OffsetDateTime

data class AppUpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val downloadUrl: String,
    val changelog: String,
    val updatedAtMillis: Long,
)

object AppUpdateChecker {
    const val RELEASES_LATEST_URL = "https://api.github.com/repos/Awilern/CoreXSU/releases/latest"

    private const val UPDATE_REPO_OWNER = "Awilern"
    private const val UPDATE_REPO_NAME = "CoreXSU"
    private const val UPDATE_TIMEOUT_MILLIS = 8_000L

    private val JSON = Json {
        ignoreUnknownKeys = true
        isLenient = false
        explicitNulls = false
    }

    /**
     * A build number is a 4..6 digit run after a separator, e.g. `v3.3.2-corexsu_32768` or
     * `CoreXSU_v3.3.2-corexsu_32768-debug.apk`. The version parts (`3.3.2`) are single digits
     * and never match.
     */
    private val BUILD_NUMBER = Regex("[_-](\\d{4,6})(?!\\d)")

    /** 解析 GitHub releases/latest JSON；无可用 APK 资产或 JSON 非法时返回 null。 */
    fun parse(releaseJson: String): AppUpdateInfo? {
        val root = try {
            JSON.parseToJsonElement(releaseJson)
        } catch (e: SerializationException) {
            return null
        } catch (e: IllegalArgumentException) {
            return null
        }
        val release = root as? JsonObject ?: return null
        val assets = release["assets"] as? JsonArray ?: return null

        val tagName = release.stringOrNull("tag_name")
        val releaseName = release.stringOrNull("name")
        val releaseUpdatedAt = parseTimestamp(release.stringOrNull("updated_at"))

        val candidates = assets.mapNotNull { element ->
            val asset = element as? JsonObject ?: return@mapNotNull null
            val name = asset.stringOrNull("name") ?: return@mapNotNull null
            if (!name.endsWith(".apk", ignoreCase = true)) return@mapNotNull null
            if (!name.contains(UPDATE_REPO_NAME, ignoreCase = true)) return@mapNotNull null
            val url = asset.stringOrNull("browser_download_url") ?: return@mapNotNull null
            if (!isAllowedDownloadUrl(url)) return@mapNotNull null
            val updatedAt = maxOf(parseTimestamp(asset.stringOrNull("updated_at")), releaseUpdatedAt)
            AssetCandidate(name = name, url = url, updatedAtMillis = updatedAt)
        }
        // Prefer assets whose name starts with CoreXSU, then those merely containing it.
        val asset = candidates.firstOrNull { it.name.startsWith(UPDATE_REPO_NAME, ignoreCase = true) }
            ?: candidates.firstOrNull()
            ?: return null

        val versionCode = parseVersionCode(tagName) ?: parseVersionCode(asset.name) ?: 0
        val versionName = tagName?.takeIf { it.isNotBlank() }
            ?: releaseName?.takeIf { it.isNotBlank() }
            ?: asset.name
        return AppUpdateInfo(
            versionName = versionName,
            versionCode = versionCode,
            downloadUrl = asset.url,
            changelog = release.stringOrNull("body")?.trim().orEmpty(),
            updatedAtMillis = asset.updatedAtMillis,
        )
    }

    /** 见上面的版本/更新时间比较规则。 */
    fun isUpdateAvailable(
        currentVersionCode: Long,
        currentInstalledAtMillis: Long,
        info: AppUpdateInfo,
    ): Boolean {
        if (info.versionCode > 0) {
            val releaseVersionCode = info.versionCode.toLong()
            if (releaseVersionCode > currentVersionCode) return true
            if (releaseVersionCode < currentVersionCode) return false
        }
        // Same version code, or the release carries no parseable build number: only a newer
        // `updated_at` counts as an update because assets are replaced in place.
        return info.updatedAtMillis > currentInstalledAtMillis
    }

    /** 请求 RELEASES_LATEST_URL 并解析；网络/HTTP 错误返回 null，CancellationException 必须重新抛出。 */
    suspend fun fetchLatest(): AppUpdateInfo? {
        val request = Request.Builder()
            .url(RELEASES_LATEST_URL)
            .header("Accept", "application/vnd.github+json")
            .build()
        return try {
            val body = ksuApp.updateHttpClient.newCall(request).readBody(timeoutMillis = UPDATE_TIMEOUT_MILLIS) {
                it.string()
            }
            parse(body)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private data class AssetCandidate(
        val name: String,
        val url: String,
        val updatedAtMillis: Long,
    )

    private fun JsonObject.stringOrNull(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun parseVersionCode(text: String?): Int? {
        if (text.isNullOrBlank()) return null
        val match = BUILD_NUMBER.find(text) ?: return null
        return match.groupValues[1].toIntOrNull()
    }

    private fun parseTimestamp(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        return runCatching { OffsetDateTime.parse(iso).toInstant().toEpochMilli() }.getOrDefault(0L)
    }

    /** Only `https://github.com/Awilern/CoreXSU/releases/download/<tag>/<file>` is accepted. */
    private fun isAllowedDownloadUrl(url: String): Boolean {
        if (!RegistryUrls.isAllowedReleaseDownloadUrl(url)) return false
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        val rawPath = uri.rawPath ?: return false
        val segments = rawPath.removePrefix("/").split('/')
        return segments.size >= 6 &&
            segments[0] == UPDATE_REPO_OWNER &&
            segments[1] == UPDATE_REPO_NAME &&
            segments[2] == "releases" &&
            segments[3] == "download"
    }
}
