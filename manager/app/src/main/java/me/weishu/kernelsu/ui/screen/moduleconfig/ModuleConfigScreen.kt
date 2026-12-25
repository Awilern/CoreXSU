package me.weishu.kernelsu.ui.screen.moduleconfig

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import me.weishu.kernelsu.ui.LocalUiMode
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.navigation3.LocalNavigator
import me.weishu.kernelsu.ui.viewmodel.ModuleConfigViewModel

@Composable
fun ModuleConfigScreen(moduleId: String, moduleName: String) {
    val navigator = LocalNavigator.current
    val viewModel = viewModel<ModuleConfigViewModel>(
        key = "module-config-$moduleId",
        factory = viewModelFactory {
            initializer { ModuleConfigViewModel(moduleId, moduleName) }
        },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message = state.message
    LaunchedEffect(message) {
        if (message != null) viewModel.consumeMessage()
    }
    val backAction: () -> Unit = { navigator.pop() }
    val actions = viewModel.actions.copy(onBack = backAction)

    when (LocalUiMode.current) {
        UiMode.Miuix -> ModuleConfigScreenMiuix(state, actions)
        UiMode.Material -> ModuleConfigScreenMaterial(state, actions)
    }
}
