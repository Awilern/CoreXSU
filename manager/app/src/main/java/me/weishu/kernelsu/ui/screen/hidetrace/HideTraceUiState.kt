package me.weishu.kernelsu.ui.screen.hidetrace

data class HideTraceUiState(
    val suCompatStatus: String = "",
    val suCompatMode: Int = 0,
    val kernelUmountStatus: String = "",
    val isKernelUmountEnabled: Boolean = false,
    val selinuxHideStatus: String = "",
    val isSelinuxHideEnabled: Boolean = false,
    val sulogStatus: String = "",
    val isSulogEnabled: Boolean = false,
    val adbRootStatus: String = "",
    val isAdbRootEnabled: Boolean = false,
    val shellSuAdbOnlyStatus: String = "",
    val isShellSuAdbOnlyEnabled: Boolean = false,
    val isDefaultUmountModules: Boolean = false,
    val susfsAvailable: Boolean = false,
    val susfsVersion: String = "",
    val susfsLoading: Boolean = false,
    val isBusy: Boolean = false,
    val isPreview: Boolean = false,
)

data class HideTraceActions(
    val onBack: () -> Unit,
    val onRefresh: () -> Unit,
    val onSetSuCompatMode: (Int) -> Unit,
    val onSetKernelUmountEnabled: (Boolean) -> Unit,
    val onSetSelinuxHideEnabled: (Boolean) -> Unit,
    val onSetSulogEnabled: (Boolean) -> Unit,
    val onSetAdbRootEnabled: (Boolean) -> Unit,
    val onSetShellSuAdbOnlyEnabled: (Boolean) -> Unit,
    val onSetDefaultUmountModules: (Boolean) -> Unit,
    val onClearSulog: () -> Unit,
    val onLoadSusfs: () -> Unit,
    val onUnloadSusfs: () -> Unit,
    val onQuickHide: () -> Unit,
)
