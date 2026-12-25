package me.weishu.kernelsu.ui.viewmodel

import androidx.compose.runtime.Immutable
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.theme.AppSettings

@Immutable
data class MainActivityUiState(
    val appSettings: AppSettings,
    val pageScale: Float,
    val enableBlur: Boolean,
    val enableFloatingBottomBar: Boolean,
    val enableNavigationBadge: Boolean,
    val enableSwipeDismiss: Boolean,
    val pagerInterceptionMode: Int,
    val moduleDescriptionMaxLines: Int = 4,
    val uiMode: UiMode,
    val customBackground: String = "",
    val customBackgroundOpacity: Float = 1f,
    val customBackgroundOffsetX: Float = 0f,
    val customBackgroundOffsetY: Float = 0f,
    val customBackgroundZoom: Float = 1f,
    val lspEnabled: Boolean = false,
)
