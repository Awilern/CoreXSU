package me.weishu.kernelsu.ui.viewmodel

import android.system.OsConstants
import java.io.File
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.topjohnwu.superuser.ShellUtils
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.data.repository.SettingsRepository
import me.weishu.kernelsu.data.repository.SettingsRepositoryImpl
import me.weishu.kernelsu.ksuApp
import me.weishu.kernelsu.ui.screen.hidetrace.HideTraceUiState
import me.weishu.kernelsu.ui.util.KsuCli
import me.weishu.kernelsu.ui.util.getCurrentKmi
import me.weishu.kernelsu.ui.util.getRootShell
import me.weishu.kernelsu.ui.util.deleteSulogFile
import me.weishu.kernelsu.ui.util.listSulogFiles

/**
 * Drives the HideTrace page: aggregates kernel feature switches and trace cleanup helpers.
 */
class HideTraceViewModel(
    private val repo: SettingsRepository = SettingsRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(HideTraceUiState())
    val uiState: StateFlow<HideTraceUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            val suCompatStatus = repo.getSuCompatStatus()
            val suCompatPersistValue = repo.getSuCompatPersistValue()
            val isSuEnabled = repo.isSuEnabled()
            val suCompatMode = when {
                suCompatStatus == "forced" -> if (isSuEnabled) 0 else 2
                suCompatPersistValue == 0L -> 2
                !isSuEnabled -> 1
                else -> 0
            }

            val kernelUmountStatus = repo.getKernelUmountStatus()
            val isKernelUmountEnabled = repo.isKernelUmountEnabled()
            val selinuxHideStatus = repo.getSelinuxHideStatus()
            val isSelinuxHideEnabled = repo.isSelinuxHideEnabled()

            val sulogStatus = repo.getSulogStatus()
            val isSulogEnabled = if (sulogStatus == "forced") {
                repo.getSulogValue() == 1L
            } else {
                repo.getSulogPersistValue() == 1L
            }

            val adbRootStatus = repo.getAdbRootStatus()
            val isAdbRootEnabled = if (adbRootStatus == "forced") {
                repo.getAdbRootValue() == 1L
            } else {
                repo.getAdbRootPersistValue() == 1L
            }

            val shellSuAdbOnlyStatus = repo.getShellSuAdbOnlyStatus()
            val isShellSuAdbOnlyEnabled = if (shellSuAdbOnlyStatus == "forced") {
                repo.getShellSuAdbOnlyValue() == 1L
            } else {
                repo.getShellSuAdbOnlyPersistValue() == 1L
            }

            val isDefaultUmountModules = repo.isDefaultUmountModules()
            val susfsVersion = detectSusfsVersion()

            _uiState.update {
                it.copy(
                    suCompatStatus = suCompatStatus,
                    suCompatMode = suCompatMode,
                    kernelUmountStatus = kernelUmountStatus,
                    isKernelUmountEnabled = isKernelUmountEnabled,
                    selinuxHideStatus = selinuxHideStatus,
                    isSelinuxHideEnabled = isSelinuxHideEnabled,
                    sulogStatus = sulogStatus,
                    isSulogEnabled = isSulogEnabled,
                    adbRootStatus = adbRootStatus,
                    isAdbRootEnabled = isAdbRootEnabled,
                    shellSuAdbOnlyStatus = shellSuAdbOnlyStatus,
                    isShellSuAdbOnlyEnabled = isShellSuAdbOnlyEnabled,
                    isDefaultUmountModules = isDefaultUmountModules,
                    susfsAvailable = susfsVersion != null,
                    susfsVersion = susfsVersion.orEmpty(),
                )
            }
        }
    }

    /**
     * SUSFS is provided by an optional guard LKM (or built into the kernel). Probe the
     * control nodes it exposes; missing nodes simply mean SUSFS is not loaded.
     */
    private suspend fun detectSusfsVersion(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val shell = KsuCli.SHELL
            val out = shell.newJob()
                .add(
                    "for f in /proc/susfs_version /proc/susfs_kstat /proc/susfs_open_redirect " +
                        "/proc/susfs_avc_spoof /proc/susfs_enable_log /proc/susfs_hide_mounts; do " +
                        "[ -e \"\$f\" ] && echo \"\$f\"; done"
                )
                .to(ArrayList<String>(), null)
                .exec().out
            if (out.none { it.isNotBlank() }) {
                return@runCatching null
            }
            val version = shell.newJob()
                .add("[ -r /proc/susfs_version ] && cat /proc/susfs_version || echo ''")
                .to(ArrayList<String>(), null)
                .exec().out.joinToString(" ").trim()
            version.ifBlank { "SUSFS" }
        }.getOrNull()
    }

    fun setSuCompatMode(mode: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            when (mode) {
                0 -> if (repo.setSuEnabled(true)) {
                    repo.execKsudFeatureSave()
                    repo.setSuCompatModePref(0)
                    _uiState.update { it.copy(suCompatMode = 0) }
                }

                1 -> if (repo.setSuEnabled(true)) {
                    repo.execKsudFeatureSave()
                    if (repo.setSuEnabled(false)) {
                        repo.setSuCompatModePref(0)
                        _uiState.update { it.copy(suCompatMode = 1) }
                    }
                }

                2 -> if (repo.setSuEnabled(false)) {
                    repo.execKsudFeatureSave()
                    repo.setSuCompatModePref(2)
                    _uiState.update { it.copy(suCompatMode = 2) }
                }
            }
        }
    }

    fun setKernelUmountEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setKernelUmountEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isKernelUmountEnabled = enabled) }
            }
        }
    }

    fun setSelinuxHideEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val status = repo.setSelinuxHideEnabled(enabled)
            repo.execKsudFeatureSave()
            _uiState.update { it.copy(isSelinuxHideEnabled = enabled) }
            when (status) {
                0 -> {}
                -OsConstants.EAGAIN -> {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            ksuApp,
                            R.string.settings_selinux_hide_reboot_required,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                else -> {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            ksuApp,
                            ksuApp.getString(R.string.settings_selinux_hide_failed, status),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    fun setSulogEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setSulogEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isSulogEnabled = enabled) }
            }
        }
    }

    fun setAdbRootEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setAdbRootEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isAdbRootEnabled = enabled) }
            }
        }
    }

    fun setShellSuAdbOnlyEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setShellSuAdbOnlyEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isShellSuAdbOnlyEnabled = enabled) }
            }
        }
    }

    fun setDefaultUmountModules(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setDefaultUmountModules(enabled)) {
                _uiState.update { it.copy(isDefaultUmountModules = enabled) }
            }
        }
    }

    /**
     * One-tap "quick hide": enable kernel umount, SELinux modification hiding and
     * shell-su-adb-only, disable SU logging, turn on default module umount, then save.
     */
    fun applyQuickHide() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setKernelUmountEnabled(true)
            repo.setSelinuxHideEnabled(true)
            repo.setSulogEnabled(false)
            repo.setShellSuAdbOnlyEnabled(true)
            repo.setDefaultUmountModules(true)
            repo.execKsudFeatureSave()
            refresh()
            withContext(Dispatchers.Main) {
                Toast.makeText(ksuApp, R.string.hide_trace_quick_hide_done, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Load the bundled SUSFS guard LKM for the running KMI.
     *
     * The module is shipped as an app asset (assets/susfs/susfs_guard_lkm-<kmi>.ko) and copied
     * to /data/adb/ksu/susfs/ before calling `ksud insmod`, which resolves non-exported
     * symbols through the KernelSU driver. Requires KernelSU + root.
     */
    fun loadSusfs() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(susfsLoading = true) }
            val ok = runCatching {
                val kmi = runCatching { getCurrentKmi() }.getOrNull()?.trim().orEmpty()
                val assetNames = ksuApp.assets.list("susfs").orEmpty()
                val assetName = when {
                    assetNames.isEmpty() -> null
                    kmi.isNotBlank() && assetNames.contains("susfs_guard_lkm-$kmi.ko") -> "susfs_guard_lkm-$kmi.ko"
                    else -> assetNames.firstOrNull { it.endsWith(".ko") }
                } ?: return@runCatching false
                val dir = "/data/adb/ksu/susfs"
                val cached = File(ksuApp.cacheDir, assetName)
                ksuApp.assets.open("susfs/$assetName").use { input ->
                    cached.outputStream().use { output -> input.copyTo(output) }
                }
                val shell = getRootShell()
                ShellUtils.fastCmd(shell, "mkdir -p $dir")
                ShellUtils.fastCmd(shell, "cp -f ${cached.absolutePath} $dir/$assetName && chmod 644 $dir/$assetName")
                ShellUtils.fastCmdResult(shell, "/data/adb/ksud insmod $dir/$assetName 2>&1")
            }.getOrDefault(false)
            _uiState.update { it.copy(susfsLoading = false) }
            refresh()
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    ksuApp,
                    ksuApp.getString(if (ok) R.string.hide_trace_susfs_load_ok else R.string.hide_trace_susfs_load_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    /** Unload the SUSFS guard LKM (`rmmod susfs_guard_lkm`). */
    fun unloadSusfs() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(susfsLoading = true) }
            val ok = runCatching {
                ShellUtils.fastCmdResult(getRootShell(), "rmmod susfs_guard_lkm 2>&1")
            }.getOrDefault(false)
            _uiState.update { it.copy(susfsLoading = false) }
            refresh()
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    ksuApp,
                    ksuApp.getString(if (ok) R.string.hide_trace_susfs_unload_ok else R.string.hide_trace_susfs_unload_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    /** One-tap cleanup: delete all SU log files (sulog-*.log under /data/adb/ksu/log). */
    fun clearSulog() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true) }
            val files = runCatching { listSulogFiles() }.getOrDefault(emptyList())
            var removed = 0
            files.forEach { file ->
                if (runCatching { deleteSulogFile(file.path) }.getOrDefault(false)) {
                    removed++
                }
            }
            _uiState.update { it.copy(isBusy = false) }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    ksuApp,
                    ksuApp.getString(R.string.hide_trace_clear_sulog_done, removed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
