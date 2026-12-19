package me.weishu.kernelsu.ui.screen.moduleconfig

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.material.ExpressiveDialog
import me.weishu.kernelsu.ui.component.material.ExpressiveScaffold
import me.weishu.kernelsu.ui.component.material.SegmentedColumn
import me.weishu.kernelsu.ui.component.material.SegmentedListItem
import me.weishu.kernelsu.ui.component.material.TopBarBackButton
import me.weishu.kernelsu.ui.component.material.expressiveTopAppBarColors

@Composable
fun ModuleConfigScreenMaterial(
    state: ModuleConfigUiState,
    actions: ModuleConfigActions,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val edit = state.editState

    if (edit != null) {
        ExpressiveDialog(
            onDismissRequest = actions.onDismissEdit,
            title = {
                Text(
                    stringResource(
                        if (edit.isNew) R.string.module_config_new else R.string.module_config_edit
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = edit.key,
                        onValueChange = actions.onKeyChange,
                        enabled = edit.isNew,
                        label = { Text(stringResource(R.string.module_config_key)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = edit.value,
                        onValueChange = actions.onValueChange,
                        label = { Text(stringResource(R.string.module_config_value)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = edit.key.trim().isNotEmpty(),
                    onClick = { actions.onSaveEdit(edit.key, edit.value) },
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = actions.onDismissEdit) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }

    ExpressiveScaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(state.moduleName.ifBlank { state.moduleId }) },
                navigationIcon = { TopBarBackButton(onClick = actions.onBack) },
                colors = expressiveTopAppBarColors(),
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.module_config_summary, state.moduleId),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                if (state.needRoot) {
                    item {
                        SegmentedColumn(modifier = Modifier.fillMaxWidth()) {
                            item {
                                SegmentedListItem(
                                    headlineContent = { Text(stringResource(R.string.module_config_need_root)) },
                                )
                            }
                        }
                    }
                }
                if (!state.loading && !state.needRoot && state.entries.isEmpty()) {
                    item {
                        SegmentedColumn(modifier = Modifier.fillMaxWidth()) {
                            item {
                                SegmentedListItem(
                                    headlineContent = { Text(stringResource(R.string.module_config_empty)) },
                                )
                            }
                        }
                    }
                }
                if (state.entries.isNotEmpty()) {
                    item {
                        SegmentedColumn(modifier = Modifier.fillMaxWidth()) {
                            state.entries.forEach { entry ->
                                item {
                                    SegmentedListItem(
                                        onClick = { actions.onEditEntry(entry) },
                                        headlineContent = { Text(entry.key) },
                                        supportingContent = { Text(entry.value) },
                                        trailingContent = {
                                            TextButton(onClick = { actions.onDeleteEntry(entry.key) }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = stringResource(R.string.module_config_delete),
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    SegmentedColumn(modifier = Modifier.fillMaxWidth()) {
                        item {
                            SegmentedListItem(
                                onClick = actions.onNewEntry,
                                headlineContent = { Text(stringResource(R.string.module_config_new)) },
                                leadingContent = {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                },
                            )
                        }
                        item {
                            SegmentedListItem(
                                onClick = actions.onClearAll,
                                headlineContent = { Text(stringResource(R.string.module_config_clear_all)) },
                                leadingContent = {
                                    Icon(Icons.Filled.Delete, contentDescription = null)
                                },
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}
