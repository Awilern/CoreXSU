package me.weishu.kernelsu.ui.screen.moduleconfig

import androidx.compose.runtime.Immutable
import me.weishu.kernelsu.core.ksu.ModuleConfigEntry

/** Editing target of the module config dialog: [isNew] means adding a brand-new key. */
@Immutable
data class ModuleConfigEditState(
    val isNew: Boolean,
    val key: String,
    val value: String,
)

@Immutable
data class ModuleConfigUiState(
    val moduleId: String,
    val moduleName: String,
    val entries: List<ModuleConfigEntry> = emptyList(),
    val loading: Boolean = true,
    val needRoot: Boolean = false,
    val message: String? = null,
    val editState: ModuleConfigEditState? = null,
)

@Immutable
data class ModuleConfigActions(
    val onBack: () -> Unit,
    val onRefresh: () -> Unit,
    val onNewEntry: () -> Unit,
    val onEditEntry: (ModuleConfigEntry) -> Unit,
    val onDismissEdit: () -> Unit,
    val onKeyChange: (String) -> Unit,
    val onValueChange: (String) -> Unit,
    val onSaveEdit: (key: String, value: String) -> Unit,
    val onDeleteEntry: (String) -> Unit,
    val onClearAll: () -> Unit,
)
