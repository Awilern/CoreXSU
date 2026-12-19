package me.weishu.kernelsu.ui.screen.hidetrace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.ui.LocalUiMode
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.navigation3.LocalNavigator
import me.weishu.kernelsu.ui.viewmodel.HideTraceViewModel

/**
 * Central place for KernelSU hiding / trace-related switches and one-tap cleanups.
 *
 * @param onBack overriding back handling (used by the standalone preview launcher entry).
 * @param preview when true the page renders all controls enabled and simulates toggles locally,
 *                even if KernelSU is not installed / not recognized as manager.
 */
@Composable
fun HideTraceScreen(
    onBack: (() -> Unit)? = null,
    preview: Boolean = false,
) {
    val viewModel = viewModel<HideTraceViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Without KernelSU manager recognition (e.g. plain APK install / non-root device)
    // fall back to preview mode so every control can still be exercised.
    val effectivePreview = preview || !Natives.isManager

    val backAction: () -> Unit = if (onBack != null) {
        onBack
    } else {
        val navigator = LocalNavigator.current
        dropUnlessResumed { navigator.pop() }
    }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    val baseState = HideTraceUiState(
        suCompatStatus = uiState.suCompatStatus,
        suCompatMode = uiState.suCompatMode,
        kernelUmountStatus = uiState.kernelUmountStatus,
        isKernelUmountEnabled = uiState.isKernelUmountEnabled,
        selinuxHideStatus = uiState.selinuxHideStatus,
        isSelinuxHideEnabled = uiState.isSelinuxHideEnabled,
        sulogStatus = uiState.sulogStatus,
        isSulogEnabled = uiState.isSulogEnabled,
        adbRootStatus = uiState.adbRootStatus,
        isAdbRootEnabled = uiState.isAdbRootEnabled,
        shellSuAdbOnlyStatus = uiState.shellSuAdbOnlyStatus,
        isShellSuAdbOnlyEnabled = uiState.isShellSuAdbOnlyEnabled,
        isDefaultUmountModules = uiState.isDefaultUmountModules,
        susfsAvailable = uiState.susfsAvailable,
        susfsVersion = uiState.susfsVersion,
        susfsLoading = uiState.susfsLoading,
        isBusy = uiState.isBusy,
        isPreview = effectivePreview,
    )
    var previewState by remember(effectivePreview) { mutableStateOf<HideTraceUiState?>(null) }
    val state = previewState ?: baseState
    fun currentState(): HideTraceUiState = previewState ?: baseState

    val actions = HideTraceActions(
        onBack = backAction,
        onRefresh = {
            previewState = null
            viewModel.refresh()
        },
        onSetSuCompatMode = { mode ->
            if (effectivePreview) previewState = currentState().copy(suCompatMode = mode)
            else viewModel.setSuCompatMode(mode)
        },
        onSetKernelUmountEnabled = { enabled ->
            if (effectivePreview) previewState = currentState().copy(isKernelUmountEnabled = enabled)
            else viewModel.setKernelUmountEnabled(enabled)
        },
        onSetSelinuxHideEnabled = { enabled ->
            if (effectivePreview) previewState = currentState().copy(isSelinuxHideEnabled = enabled)
            else viewModel.setSelinuxHideEnabled(enabled)
        },
        onSetSulogEnabled = { enabled ->
            if (effectivePreview) previewState = currentState().copy(isSulogEnabled = enabled)
            else viewModel.setSulogEnabled(enabled)
        },
        onSetAdbRootEnabled = { enabled ->
            if (effectivePreview) previewState = currentState().copy(isAdbRootEnabled = enabled)
            else viewModel.setAdbRootEnabled(enabled)
        },
        onSetShellSuAdbOnlyEnabled = { enabled ->
            if (effectivePreview) previewState = currentState().copy(isShellSuAdbOnlyEnabled = enabled)
            else viewModel.setShellSuAdbOnlyEnabled(enabled)
        },
        onSetDefaultUmountModules = { enabled ->
            if (effectivePreview) previewState = currentState().copy(isDefaultUmountModules = enabled)
            else viewModel.setDefaultUmountModules(enabled)
        },
        onClearSulog = viewModel::clearSulog,
        onLoadSusfs = viewModel::loadSusfs,
        onUnloadSusfs = viewModel::unloadSusfs,
        onQuickHide = if (effectivePreview) { { previewState = currentState().copy(isKernelUmountEnabled = true, isSelinuxHideEnabled = true, isSulogEnabled = false, isShellSuAdbOnlyEnabled = true, isDefaultUmountModules = true) } } else viewModel::applyQuickHide,
    )

    when (LocalUiMode.current) {
        UiMode.Miuix -> HideTraceScreenMiuix(state, actions)
        UiMode.Material -> HideTraceScreenMaterial(state, actions)
    }
}
