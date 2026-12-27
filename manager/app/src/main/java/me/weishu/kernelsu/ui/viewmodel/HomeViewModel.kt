package me.weishu.kernelsu.ui.viewmodel

import android.os.Build
import android.os.SystemClock
import android.system.Os
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.BuildConfig
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.data.repository.SettingsRepository
import me.weishu.kernelsu.data.repository.SettingsRepositoryImpl
import me.weishu.kernelsu.data.update.AppUpdateChecker
import me.weishu.kernelsu.getKernelVersion
import me.weishu.kernelsu.ksuApp
import me.weishu.kernelsu.ui.screen.home.HomeUiState
import me.weishu.kernelsu.ui.screen.home.SystemInfo
import me.weishu.kernelsu.ui.screen.home.getManagerVersion
import me.weishu.kernelsu.ui.util.getSELinuxStatusRaw
import me.weishu.kernelsu.ui.util.module.LatestVersionInfo
import me.weishu.kernelsu.ui.util.resolveDeviceName
import me.weishu.kernelsu.core.ksu.isFullFeatured
import me.weishu.kernelsu.core.ksu.refreshFullFeatured

class HomeViewModel(
    private val settingsRepo: SettingsRepository = SettingsRepositoryImpl()
) : ViewModel() {

    private companion object {
        const val UPDATE_CHECK_INTERVAL_MILLIS = 60 * 60 * 1_000L
        const val UPDATE_RETRY_INTERVAL_MILLIS = 5 * 60 * 1_000L
    }

    private val _uiState = MutableStateFlow(buildState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var updateCheckInProgress = false
    private var nextUpdateCheckAt = 0L

    fun refresh() {
        viewModelScope.launch {
            refreshFullFeatured()
            val baseState = withContext(Dispatchers.IO) { buildState() }
            _uiState.update { baseState.copy(latestVersionInfo = it.latestVersionInfo) }
            if (!baseState.checkUpdateEnabled || updateCheckInProgress ||
                SystemClock.elapsedRealtime() < nextUpdateCheckAt
            ) return@launch

            updateCheckInProgress = true
            try {
                val latestVersionInfo = try {
                    AppUpdateChecker.fetchLatest()?.let { info ->
                        LatestVersionInfo(
                            versionCode = info.versionCode,
                            downloadUrl = info.downloadUrl,
                            changelog = info.changelog,
                            versionName = info.versionName,
                            updatedAtMillis = info.updatedAtMillis
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
                val interval = if (latestVersionInfo != null) {
                    _uiState.update { it.copy(latestVersionInfo = latestVersionInfo) }
                    UPDATE_CHECK_INTERVAL_MILLIS
                } else {
                    UPDATE_RETRY_INTERVAL_MILLIS
                }
                nextUpdateCheckAt = SystemClock.elapsedRealtime() + interval
            } finally {
                updateCheckInProgress = false
            }
        }
    }

    private fun buildState(): HomeUiState {
        val kernelVersion = getKernelVersion()
        val isManager = Natives.isManager
        val ksuVersion = if (isManager) Natives.version else null
        val kernelUAPIVersion = if (isManager) Natives.kernelUAPIVersion else null
        val managerUAPIVersion = Natives.managerUAPIVersion
        val lkmMode = ksuVersion?.let { if (kernelVersion.isGKI()) Natives.isLkmMode else null }
        // Read the process-wide cache instead of doing a blocking root handshake on the caller
        // thread; refresh() updates the cache on Dispatchers.IO before rebuilding the state.
        val isRootAvailable = isManager && isFullFeatured()
        val managerVersion = getManagerVersion(ksuApp)

        return HomeUiState(
            kernelVersion = kernelVersion,
            ksuVersion = ksuVersion,
            lkmMode = lkmMode,
            isLkmBundled = lkmMode == true && Natives.isLkmBundled,
            isManager = isManager,
            isManagerPrBuild = BuildConfig.IS_PR_BUILD,
            isKernelPrBuild = Natives.isPrBuild,
            requiresNewKernel = isManager && Natives.managerUAPIVersion > Natives.kernelUAPIVersion,
            requiresNewManager = isManager && Natives.managerUAPIVersion < Natives.kernelUAPIVersion,
            kernelUAPIVersion = kernelUAPIVersion,
            managerUAPIVersion = managerUAPIVersion,
            isRootAvailable = isRootAvailable,
            isSafeMode = Natives.isSafeMode,
            isLateLoadMode = Natives.isLateLoadMode,
            checkUpdateEnabled = settingsRepo.checkUpdate,
            latestVersionInfo = LatestVersionInfo(),
            currentManagerVersionCode = managerVersion.versionCode,
            currentManagerUpdateTime = managerVersion.lastUpdateTime,
            systemInfo = SystemInfo(
                kernelVersion = Os.uname().release,
                managerVersion = "${managerVersion.versionName} (${managerVersion.versionCode}-${managerUAPIVersion})",
                deviceModel = resolveDeviceName(),
                fingerprint = Build.FINGERPRINT,
                selinuxStatus = getSELinuxStatusRaw(),
                seccompStatus = runCatching {
                    Os.prctl(21 /* PR_GET_SECCOMP */, 0, 0, 0, 0)
                }.getOrDefault(-1),
            ),
        )
    }
}
