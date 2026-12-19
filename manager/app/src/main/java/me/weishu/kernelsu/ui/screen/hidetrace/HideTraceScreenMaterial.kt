package me.weishu.kernelsu.ui.screen.hidetrace

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.material.ExpressiveScaffold
import me.weishu.kernelsu.ui.component.material.SegmentedColumn
import me.weishu.kernelsu.ui.component.material.SegmentedDropdownItem
import me.weishu.kernelsu.ui.component.material.SegmentedListItem
import me.weishu.kernelsu.ui.component.material.SegmentedSwitchItem
import me.weishu.kernelsu.ui.component.material.TopBarBackButton
import me.weishu.kernelsu.ui.component.material.expressiveTopAppBarColors
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import me.weishu.kernelsu.ui.component.dialog.rememberConfirmDialog

@Composable
fun HideTraceScreenMaterial(
    state: HideTraceUiState,
    actions: HideTraceActions,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    var showConfirm by remember { mutableStateOf(false) }
    val confirmDialog = rememberConfirmDialog(
        onConfirm = {
            showConfirm = false
            actions.onClearSulog()
        },
        onDismiss = { showConfirm = false }
    )
    if (showConfirm) {
        confirmDialog.showConfirm(
            title = stringResource(R.string.hide_trace_clear_sulog),
            content = stringResource(R.string.hide_trace_clear_sulog_confirm),
            confirm = stringResource(R.string.confirm),
            dismiss = stringResource(R.string.download_cancel),
        )
    }

    ExpressiveScaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.hide_trace)) },
                navigationIcon = {
                    TopBarBackButton(onClick = actions.onBack)
                },
                colors = expressiveTopAppBarColors(),
                scrollBehavior = scrollBehavior
            )
        },
    ) { innerPadding ->
        val ksuValid = Natives.isManager || state.isPreview
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) {
            item {
                Text(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    text = stringResource(R.string.hide_trace_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (ksuValid) {
                item {
                val suCompatModeItems = listOf(
                    stringResource(id = R.string.settings_mode_enable_by_default),
                    stringResource(id = R.string.settings_mode_disable_until_reboot),
                    stringResource(id = R.string.settings_mode_disable_always),
                )
                SegmentedColumn(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                    content = listOf(
                        {
                            val summary = when (state.suCompatStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_sucompat_summary)
                            }
                            SegmentedDropdownItem(
                                icon = Icons.Filled.AdminPanelSettings,
                                title = stringResource(id = R.string.settings_sucompat),
                                summary = summary,
                                items = suCompatModeItems,
                                enabled = state.isPreview || state.suCompatStatus == "supported",
                                selectedIndex = state.suCompatMode,
                                onItemSelected = actions.onSetSuCompatMode
                            )
                        },
                        {
                            val summary = when (state.kernelUmountStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_kernel_umount_summary)
                            }
                            SegmentedSwitchItem(
                                icon = Icons.Filled.Shield,
                                title = stringResource(id = R.string.settings_kernel_umount),
                                summary = summary,
                                enabled = state.isPreview || state.kernelUmountStatus == "supported",
                                checked = state.isKernelUmountEnabled,
                                onCheckedChange = actions.onSetKernelUmountEnabled
                            )
                        },
                        {
                            val summary = when (state.selinuxHideStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_selinux_hide_summary)
                            }
                            SegmentedSwitchItem(
                                icon = Icons.Filled.Security,
                                title = stringResource(id = R.string.settings_selinux_hide),
                                summary = summary,
                                enabled = state.isPreview || state.selinuxHideStatus == "supported",
                                checked = state.isSelinuxHideEnabled,
                                onCheckedChange = actions.onSetSelinuxHideEnabled
                            )
                        },
                        {
                            val summary = when (state.sulogStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_sulog_summary)
                            }
                            SegmentedSwitchItem(
                                icon = Icons.Filled.Lock,
                                title = stringResource(id = R.string.settings_sulog),
                                summary = summary,
                                enabled = state.isPreview || state.sulogStatus == "supported",
                                checked = state.isSulogEnabled,
                                onCheckedChange = actions.onSetSulogEnabled
                            )
                        },
                        {
                            val summary = when (state.adbRootStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_adb_root_summary)
                            }
                            SegmentedSwitchItem(
                                icon = Icons.Filled.VisibilityOff,
                                title = stringResource(id = R.string.settings_adb_root),
                                summary = summary,
                                enabled = state.isPreview || state.adbRootStatus == "supported",
                                checked = state.isAdbRootEnabled,
                                onCheckedChange = actions.onSetAdbRootEnabled
                            )
                        },
                        {
                            val summary = when (state.shellSuAdbOnlyStatus) {
                                "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                "forced" -> stringResource(id = R.string.feature_status_forced_summary)
                                else -> stringResource(id = R.string.settings_shell_su_adb_only_summary)
                            }
                            SegmentedSwitchItem(
                                icon = Icons.Filled.VisibilityOff,
                                title = stringResource(id = R.string.settings_shell_su_adb_only),
                                summary = summary,
                                enabled = state.isPreview || state.shellSuAdbOnlyStatus == "supported",
                                checked = state.isShellSuAdbOnlyEnabled,
                                onCheckedChange = actions.onSetShellSuAdbOnlyEnabled
                            )
                        }
                    )
                )
                }
            }

            item {
            SegmentedColumn(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp),
                content = listOf(
                    {
                        SegmentedListItem(
                            onClick = actions.onQuickHide,
                            enabled = !state.isBusy,
                            headlineContent = { Text(stringResource(R.string.hide_trace_quick_hide)) },
                            supportingContent = { Text(stringResource(R.string.hide_trace_quick_hide_summary)) },
                            leadingContent = { Icon(Icons.Filled.VisibilityOff, stringResource(R.string.hide_trace_quick_hide)) }
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            icon = Icons.Filled.Shield,
                            title = stringResource(id = R.string.settings_umount_modules_default),
                            summary = stringResource(id = R.string.settings_umount_modules_default_summary),
                            checked = state.isDefaultUmountModules,
                            onCheckedChange = actions.onSetDefaultUmountModules
                        )
                    },
                    {
                        SegmentedListItem(
                            onClick = { showConfirm = true },
                            enabled = !state.isBusy,
                            headlineContent = { Text(stringResource(R.string.hide_trace_clear_sulog)) },
                            supportingContent = { Text(stringResource(R.string.hide_trace_clear_sulog_summary)) },
                            leadingContent = { Icon(Icons.Filled.DeleteSweep, stringResource(R.string.hide_trace_clear_sulog)) }
                        )
                    },
                    {
                        SegmentedListItem(
                            onClick = actions.onLoadSusfs,
                            enabled = !state.susfsLoading && !state.susfsAvailable,
                            headlineContent = { Text(stringResource(R.string.hide_trace_susfs_load)) },
                            supportingContent = { Text(stringResource(R.string.hide_trace_susfs_load_summary)) },
                            leadingContent = { Icon(Icons.Filled.Security, stringResource(R.string.hide_trace_susfs_load)) }
                        )
                    },
                    {
                        SegmentedListItem(
                            onClick = actions.onUnloadSusfs,
                            enabled = !state.susfsLoading && state.susfsAvailable,
                            headlineContent = { Text(stringResource(R.string.hide_trace_susfs_unload)) },
                            supportingContent = { Text(stringResource(R.string.hide_trace_susfs_unload_summary)) },
                            leadingContent = { Icon(Icons.Filled.DeleteSweep, stringResource(R.string.hide_trace_susfs_unload)) }
                        )
                    },
                    {
                        SegmentedListItem(
                            onClick = actions.onRefresh,
                            headlineContent = { Text(stringResource(R.string.hide_trace_refresh)) },
                            supportingContent = {
                                Text(
                                    stringResource(
                                        if (state.susfsAvailable) R.string.hide_trace_susfs_loaded else R.string.hide_trace_susfs_not_loaded,
                                        state.susfsVersion
                                    )
                                )
                            },
                            leadingContent = { Icon(Icons.Filled.Security, stringResource(R.string.hide_trace_refresh)) }
                        )
                    }
                )
            )
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}
