package me.weishu.kernelsu.data.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import me.weishu.kernelsu.data.model.AppInfo
import me.weishu.kernelsu.data.model.GroupedApps
import me.weishu.kernelsu.data.superuser.buildCachedGroups

/**
 * Process-wide app/UID cache shared by the Superuser page, App profile pages, WebUI and the
 * Application startup warm-up. Kept in the data layer so non-UI code never has to touch a
 * ViewModel.
 */
object AppCatalog {
    private const val TAG = "AppCatalog"

    private val appsLock = Any()
    private var cachedApps: List<AppInfo> = emptyList()
    private var cachedUserIds: List<Int> = emptyList()
    private var appListScan: Deferred<Result<Pair<List<AppInfo>, List<Int>>>>? = null
    private val scanScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val groupedAppsLock = Any()
    private var cachedGroupedApps: List<GroupedApps> = emptyList()

    val apps: List<AppInfo>
        get() = synchronized(appsLock) { cachedApps }

    // Callers join a scan in flight instead of starting a parallel one. useCache = false
    // still rescans when none is running, so a fresh screen sees newly installed apps.
    suspend fun loadApps(
        useCache: Boolean,
        repo: SuperUserRepository = SuperUserRepositoryImpl(),
    ): Result<Pair<List<AppInfo>, List<Int>>> {
        val scan = synchronized(appsLock) {
            if (useCache && cachedApps.isNotEmpty()) return Result.success(cachedApps to cachedUserIds)
            appListScan?.takeIf { it.isActive } ?: scanScope.async {
                repo.getAppList()
                    .onSuccess { (apps, ids) ->
                        synchronized(appsLock) {
                            cachedApps = apps
                            cachedUserIds = ids
                        }
                    }
                    .onFailure { android.util.Log.e(TAG, "loadApps failed", it) }
            }.also { appListScan = it }
        }
        return scan.await()
    }

    /** Replaces the raw cache after a profile refresh. */
    internal fun updateApps(apps: List<AppInfo>) {
        synchronized(appsLock) { cachedApps = apps }
    }

    fun getGroupedApp(uid: Int): GroupedApps? =
        synchronized(groupedAppsLock) { cachedGroupedApps.find { it.uid == uid } }

    fun setGroupedApps(grouped: List<GroupedApps>) {
        synchronized(groupedAppsLock) { cachedGroupedApps = grouped }
    }

    /**
     * Warms the cache at process start without creating a UI ViewModel. Mirrors what the
     * Superuser page's first fetch does for the shared caches.
     */
    fun preload() {
        scanScope.launch {
            loadApps(useCache = false, repo = SuperUserRepositoryImpl()).onSuccess { (apps, _) ->
                setGroupedApps(buildCachedGroups(apps))
            }
        }
    }
}
