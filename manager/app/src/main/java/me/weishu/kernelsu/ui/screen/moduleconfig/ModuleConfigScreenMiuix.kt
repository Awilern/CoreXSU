package me.weishu.kernelsu.ui.screen.moduleconfig

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.dialog.ModalGlassDialog
import me.weishu.kernelsu.ui.component.moveFocusOnTab
import me.weishu.kernelsu.ui.component.dialog.dialogActionFocus
import me.weishu.kernelsu.ui.theme.LocalEnableBlur
import me.weishu.kernelsu.ui.util.overScrollTopAppBar
import me.weishu.kernelsu.ui.util.rememberBlurBackdrop
import me.weishu.kernelsu.ui.util.shouldShowSplitPane
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun ModuleConfigScreenMiuix(
    state: ModuleConfigUiState,
    actions: ModuleConfigActions,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val edit = state.editState

    if (edit != null) {
        val keyField = remember(edit) { TextFieldState(edit.key) }
        val valueField = remember(edit) { TextFieldState(edit.value) }
        val keyFocus = remember { FocusRequester() }
        val valueFocus = remember { FocusRequester() }
        val cancelFocus = remember { FocusRequester() }
        val confirmFocus = remember { FocusRequester() }
        ModalGlassDialog(
            show = true,
            initialFocus = keyFocus,
            firstFocus = if (edit.isNew) keyFocus else valueFocus,
            lastFocus = confirmFocus,
            title = stringResource(if (edit.isNew) R.string.module_config_new else R.string.module_config_edit),
            onDismissRequest = actions.onDismissEdit,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                GlassTextField(
                    state = keyField,
                    label = stringResource(R.string.module_config_key),
                    modifier = Modifier.fillMaxWidth().focusRequester(keyFocus).moveFocusOnTab(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    readOnly = !edit.isNew,
                )
                Spacer(Modifier.height(8.dp))
                GlassTextField(
                    state = valueField,
                    label = stringResource(R.string.module_config_value),
                    modifier = Modifier.fillMaxWidth().focusRequester(valueFocus).moveFocusOnTab(),
                    lineLimits = TextFieldLineLimits.Default,
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    GlassDialogButton(
                        onClick = actions.onDismissEdit,
                        modifier = Modifier.weight(1f).dialogActionFocus(cancelFocus),
                    ) {
                        Text(stringResource(android.R.string.cancel), style = MiuixTheme.textStyles.button)
                    }
                    Spacer(Modifier.width(20.dp))
                    val keyText = keyField.text.toString()
                    GlassDialogButton(
                        enabled = keyText.trim().isNotEmpty(),
                        onClick = { actions.onSaveEdit(keyField.text.toString(), valueField.text.toString()) },
                        modifier = Modifier.weight(1f).dialogActionFocus(confirmFocus, enabled = keyText.trim().isNotEmpty()),
                        role = GlassDialogButtonRole.Primary,
                    ) {
                        Text(stringResource(android.R.string.ok), style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            GlassTopAppBar(
                expandable = !shouldShowSplitPane(),
                backdrop = backdrop,
                progressiveBlur = true,
                title = state.moduleName.ifBlank { state.moduleId },
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    GlassIconButton(onClick = actions.onBack) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.ChevronBackward.toImageVector(),
                            contentDescription = null,
                            tint = colorScheme.onBackground,
                        )
                    }
                },
            )
        },
        popupHost = { },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .scrollEndHaptic()
                    .overScrollTopAppBar(scrollBehavior)
                    .padding(horizontal = 12.dp),
                contentPadding = innerPadding,
                overscrollEffect = null,
            ) {
                item {
                    Text(
                        text = stringResource(R.string.module_config_summary, state.moduleId),
                        color = colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 12.dp, start = 8.dp, bottom = 8.dp),
                    )
                }
                if (state.needRoot) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            ArrowPreference(
                                title = stringResource(R.string.module_config_need_root),
                                onClick = {},
                            )
                        }
                    }
                }
                if (!state.loading && !state.needRoot && state.entries.isEmpty()) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            ArrowPreference(
                                title = stringResource(R.string.module_config_empty),
                                onClick = {},
                            )
                        }
                    }
                }
                if (state.entries.isNotEmpty()) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            state.entries.forEach { entry ->
                                ArrowPreference(
                                    title = entry.key,
                                    summary = entry.value,
                                    onClick = { actions.onEditEntry(entry) },
                                )
                            }
                        }
                    }
                }
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        ArrowPreference(
                            title = stringResource(R.string.module_config_new),
                            onClick = actions.onNewEntry,
                        )
                        ArrowPreference(
                            title = stringResource(R.string.module_config_clear_all),
                            onClick = actions.onClearAll,
                        )
                    }
                }
            }
        }
    }
}
