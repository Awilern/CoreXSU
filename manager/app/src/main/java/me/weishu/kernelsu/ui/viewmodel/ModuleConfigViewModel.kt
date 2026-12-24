package me.weishu.kernelsu.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ksuApp
import me.weishu.kernelsu.ui.screen.moduleconfig.ModuleConfigActions
import me.weishu.kernelsu.ui.screen.moduleconfig.ModuleConfigEditState
import me.weishu.kernelsu.ui.screen.moduleconfig.ModuleConfigUiState
import me.weishu.kernelsu.core.ksu.clearModuleConfig
import me.weishu.kernelsu.core.ksu.deleteModuleConfig
import me.weishu.kernelsu.core.ksu.getModuleConfigEntries
import me.weishu.kernelsu.core.ksu.rootAvailable
import me.weishu.kernelsu.core.ksu.setModuleConfig
import me.weishu.kernelsu.core.ksu.toggleModule

class ModuleConfigViewModel(
    private val moduleId: String,
    private val moduleName: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ModuleConfigUiState(moduleId = moduleId, moduleName = moduleName))
    val uiState: StateFlow<ModuleConfigUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    private fun refresh() {
        viewModelScope.launch {
            if (!rootAvailable()) {
                _uiState.update { it.copy(loading = false, needRoot = true, entries = emptyList()) }
                return@launch
            }
            _uiState.update { it.copy(loading = true) }
            val entries = withContext(Dispatchers.IO) {
                runCatching { getModuleConfigEntries(moduleId) }.getOrDefault(emptyList())
            }
            _uiState.update { it.copy(loading = false, entries = entries) }
        }
    }

    private fun toast(resId: Int, vararg args: Any) {
        val text = if (args.isEmpty()) ksuApp.getString(resId) else ksuApp.getString(resId, *args)
        _uiState.update { it.copy(message = text) }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    val actions = ModuleConfigActions(
        onBack = {},
        onRefresh = { refresh() },
        onNewEntry = {
            _uiState.update { it.copy(editState = ModuleConfigEditState(isNew = true, key = "", value = "")) }
        },
        onEditEntry = { entry ->
            _uiState.update { it.copy(editState = ModuleConfigEditState(isNew = false, key = entry.key, value = entry.value)) }
        },
        onDismissEdit = { _uiState.update { it.copy(editState = null) } },
        onKeyChange = { key ->
            _uiState.update { state ->
                state.editState?.let { state.copy(editState = it.copy(key = key)) } ?: state
            }
        },
        onValueChange = { value ->
            _uiState.update { state ->
                state.editState?.let { state.copy(editState = it.copy(value = value)) } ?: state
            }
        },
        onSaveEdit = { key, value ->
            viewModelScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching { setModuleConfig(moduleId, key.trim(), value) }.getOrDefault(false)
                }
                if (ok) {
                    _uiState.update { it.copy(editState = null) }
                    toast(R.string.module_config_saved)
                } else {
                    toast(R.string.module_config_save_failed)
                }
                refresh()
            }
        },
        onDeleteEntry = { key ->
            viewModelScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching { deleteModuleConfig(moduleId, key) }.getOrDefault(false)
                }
                toast(if (ok) R.string.module_config_deleted else R.string.module_config_delete_failed)
                refresh()
            }
        },
        onClearAll = {
            viewModelScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching { clearModuleConfig(moduleId) }.getOrDefault(false)
                }
                toast(if (ok) R.string.module_config_cleared else R.string.module_config_clear_failed)
                refresh()
            }
        },
    )
}
