package me.weishu.kernelsu.ui.component.background

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider as MaterialSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.material.TonalCard
import me.weishu.kernelsu.ui.screen.colorpalette.ColorPaletteScreenActions
import me.weishu.kernelsu.ui.screen.settings.SettingsUiState
import me.weishu.kernelsu.ui.util.rememberBackgroundBitmap
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Slider as MiuixSlider
import top.yukonga.miuix.kmp.basic.SliderDefaults as MiuixSliderDefaults
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme as MiuixColorScheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles as MiuixTextStyles
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val PREVIEW_MIN_ZOOM = 1f
private const val PREVIEW_MAX_ZOOM = 2.5f

/**
 * Mini layer that shows the whole background image and highlights the part the screen currently
 * shows. Dragging the highlighted box pans the crop focus; the position sliders below do the
 * same on each axis.
 */
@Composable
fun BackgroundPositionPreview(
    path: String,
    opacity: Float,
    offsetX: Float,
    offsetY: Float,
    zoom: Float,
    onSetOffset: (Float, Float) -> Unit,
    onCommitOffset: (Float, Float) -> Unit = onSetOffset,
    modifier: Modifier = Modifier,
    outlineColor: Color = Color.White,
    accentColor: Color = Color(0xFF7BD0FF),
) {
    val bitmap = rememberBackgroundBitmap(path) ?: return
    val viewportAspect = viewportAspect()
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val latestOffsetX by rememberUpdatedState(offsetX)
    val latestOffsetY by rememberUpdatedState(offsetY)
    val latestOnSetOffset by rememberUpdatedState(onSetOffset)
    val latestOnCommitOffset by rememberUpdatedState(onCommitOffset)
    val imageWidth = bitmap.width.toFloat()
    val imageHeight = bitmap.height.toFloat()

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .onSizeChanged { canvasSize = it }
            .pointerInput(path, canvasSize, imageWidth, imageHeight, zoom, viewportAspect) {
                val w = canvasSize.width.toFloat()
                val h = canvasSize.height.toFloat()
                if (w <= 0f || h <= 0f || imageWidth <= 0f || imageHeight <= 0f) return@pointerInput
                val contain = containRect(w, h, imageWidth, imageHeight)
                val spans = viewportSpans(imageWidth, imageHeight, zoom, viewportAspect)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val box = visibleRect(contain, spans, latestOffsetX, latestOffsetY)
                    if (!box.contains(down.position)) return@awaitEachGesture
                    down.consume()
                    var dragX = latestOffsetX
                    var dragY = latestOffsetY
                    try {
                        drag(down.id) { change ->
                            change.consume()
                            val (spanX, spanY) = spans
                            val dx = change.position.x - change.previousPosition.x
                            val dy = change.position.y - change.previousPosition.y
                            val deltaX = if (spanX < 0.999f) {
                                dx / contain.width * 2f / (1f - spanX)
                            } else 0f
                            val deltaY = if (spanY < 0.999f) {
                                dy / contain.height * 2f / (1f - spanY)
                            } else 0f
                            dragX = (dragX + deltaX).coerceIn(-1f, 1f)
                            dragY = (dragY + deltaY).coerceIn(-1f, 1f)
                            latestOnSetOffset(dragX, dragY)
                        }
                    } finally {
                        latestOnCommitOffset(dragX, dragY)
                    }
                }
            },
    ) {
        val w = size.width
        val h = size.height
        val contain = containRect(w, h, imageWidth, imageHeight)
        val spans = viewportSpans(imageWidth, imageHeight, zoom, viewportAspect)

        drawRect(color = Color(0xFF1B1B1F))
        drawImage(
            image = bitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(bitmap.width, bitmap.height),
            dstOffset = IntOffset(contain.left.roundToInt(), contain.top.roundToInt()),
            dstSize = IntSize(contain.width.roundToInt(), contain.height.roundToInt()),
            alpha = opacity.coerceIn(0f, 1f),
        )

        val visible = visibleRect(contain, spans, offsetX, offsetY)
        // Dim the part of the image outside the screen viewport.
        val dim = Color.Black.copy(alpha = 0.55f)
        if (visible.top > contain.top) {
            drawRect(dim, Offset(contain.left, contain.top), Size(contain.width, visible.top - contain.top))
        }
        if (visible.bottom < contain.bottom) {
            drawRect(dim, Offset(contain.left, visible.bottom), Size(contain.width, contain.bottom - visible.bottom))
        }
        if (visible.left > contain.left) {
            drawRect(dim, Offset(contain.left, visible.top), Size(visible.left - contain.left, visible.height))
        }
        if (visible.right < contain.right) {
            drawRect(dim, Offset(visible.right, visible.top), Size(contain.right - visible.right, visible.height))
        }

        drawRoundRect(
            color = outlineColor.copy(alpha = 0.55f),
            topLeft = Offset(contain.left, contain.top),
            size = Size(contain.width, contain.height),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 1f),
        )
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(visible.left, visible.top),
            size = Size(visible.width, visible.height),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = 2.5f),
        )
        val marker = 10f
        drawLine(accentColor, Offset(visible.center.x - marker, visible.top), Offset(visible.center.x + marker, visible.top), strokeWidth = 3f)
        drawLine(accentColor, Offset(visible.center.x - marker, visible.bottom), Offset(visible.center.x + marker, visible.bottom), strokeWidth = 3f)
    }
}

@Composable
private fun viewportAspect(): Float {
    val configuration = LocalConfiguration.current
    return if (configuration.screenHeightDp > 0) {
        configuration.screenWidthDp.toFloat() / configuration.screenHeightDp.toFloat()
    } else {
        9f / 16f
    }
}

private fun containRect(w: Float, h: Float, imageWidth: Float, imageHeight: Float): Rect {
    val scale = min(w / imageWidth, h / imageHeight)
    val dw = imageWidth * scale
    val dh = imageHeight * scale
    val left = (w - dw) / 2f
    val top = (h - dh) / 2f
    return Rect(left, top, left + dw, top + dh)
}

/**
 * Visible fraction of the source image along each axis for a cover-cropped screen of aspect
 * [viewportAspect] at the current [zoom]. 1 means the whole image is visible on that axis.
 */
private fun viewportSpans(
    imageWidth: Float,
    imageHeight: Float,
    zoom: Float,
    viewportAspect: Float,
): Pair<Float, Float> {
    if (imageWidth <= 0f || imageHeight <= 0f || viewportAspect <= 0f) return 1f to 1f
    val z = zoom.coerceIn(PREVIEW_MIN_ZOOM, PREVIEW_MAX_ZOOM)
    // Model a viewport of height 1 and width = viewportAspect.
    val coverScale = max(viewportAspect / imageWidth, 1f / imageHeight) * z
    val visibleWidth = (viewportAspect / (imageWidth * coverScale)).coerceIn(0f, 1f)
    val visibleHeight = (1f / (imageHeight * coverScale)).coerceIn(0f, 1f)
    return visibleWidth to visibleHeight
}

private fun visibleRect(
    contain: Rect,
    spans: Pair<Float, Float>,
    offsetX: Float,
    offsetY: Float,
): Rect {
    val (spanX, spanY) = spans
    val x0 = (1f - spanX) * (1f + offsetX.coerceIn(-1f, 1f)) / 2f
    val y0 = (1f - spanY) * (1f + offsetY.coerceIn(-1f, 1f)) / 2f
    return Rect(
        left = contain.left + x0 * contain.width,
        top = contain.top + y0 * contain.height,
        right = contain.left + (x0 + spanX) * contain.width,
        bottom = contain.top + (y0 + spanY) * contain.height,
    )
}

@Composable
fun BackgroundSettingsMiuixCard(
    state: SettingsUiState,
    actions: ColorPaletteScreenActions,
    onPick: () -> Unit,
    onClear: () -> Unit,
) {
    val hasBackground = state.customBackground.isNotBlank()
    var opacityValue by remember(state.customBackgroundOpacity) { mutableFloatStateOf(state.customBackgroundOpacity) }
    var offsetXValue by remember(state.customBackgroundOffsetX) { mutableFloatStateOf(state.customBackgroundOffsetX) }
    var offsetYValue by remember(state.customBackgroundOffsetY) { mutableFloatStateOf(state.customBackgroundOffsetY) }
    var zoomValue by remember(state.customBackgroundZoom) { mutableFloatStateOf(state.customBackgroundZoom) }

    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
        ArrowPreference(
            title = stringResource(R.string.settings_custom_background),
            summary = stringResource(
                if (hasBackground) R.string.settings_custom_background_set
                else R.string.settings_custom_background_none
            ),
            onClick = onPick,
        )
        if (hasBackground) {
            BackgroundPositionPreview(
                path = state.customBackground,
                opacity = opacityValue,
                offsetX = offsetXValue,
                offsetY = offsetYValue,
                zoom = zoomValue,
                onSetOffset = { x, y ->
                    offsetXValue = x
                    offsetYValue = y
                },
                onCommitOffset = { x, y ->
                    offsetXValue = x
                    offsetYValue = y
                    actions.onSetCustomBackgroundOffset(x, y)
                },
                modifier = Modifier.fillMaxWidth().height(170.dp),
                outlineColor = MiuixColorScheme.onSurface,
                accentColor = MiuixColorScheme.primary,
            )
            Spacer(Modifier.height(8.dp))
            MiuixText(
                text = stringResource(R.string.settings_background_preview_hint),
                color = MiuixColorScheme.onSurfaceVariantSummary,
                fontSize = MiuixTextStyles.body2.fontSize,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            MiuixBackgroundSlider(
                title = stringResource(R.string.settings_background_opacity),
                value = opacityValue,
                display = "${(opacityValue * 100).roundToInt()}%",
                range = 0f..1f,
                keyPoints = listOf(0f, 0.25f, 0.5f, 0.75f, 1f),
                onValueChange = { opacityValue = it },
                onValueChangeFinished = { actions.onSetCustomBackgroundOpacity(opacityValue) },
            )
            MiuixBackgroundSlider(
                title = stringResource(R.string.settings_background_offset_x),
                value = offsetXValue,
                display = "${(offsetXValue * 100).roundToInt()}%",
                range = -1f..1f,
                keyPoints = listOf(-1f, -0.5f, 0f, 0.5f, 1f),
                onValueChange = { offsetXValue = it },
                onValueChangeFinished = { actions.onSetCustomBackgroundOffset(offsetXValue, offsetYValue) },
            )
            MiuixBackgroundSlider(
                title = stringResource(R.string.settings_background_offset_y),
                value = offsetYValue,
                display = "${(offsetYValue * 100).roundToInt()}%",
                range = -1f..1f,
                keyPoints = listOf(-1f, -0.5f, 0f, 0.5f, 1f),
                onValueChange = { offsetYValue = it },
                onValueChangeFinished = { actions.onSetCustomBackgroundOffset(offsetXValue, offsetYValue) },
            )
            MiuixBackgroundSlider(
                title = stringResource(R.string.settings_background_zoom),
                value = zoomValue,
                display = "${(zoomValue * 100).roundToInt()}%",
                range = PREVIEW_MIN_ZOOM..PREVIEW_MAX_ZOOM,
                keyPoints = listOf(1f, 1.25f, 1.5f, 2f, 2.5f),
                onValueChange = { zoomValue = it },
                onValueChangeFinished = { actions.onSetCustomBackgroundZoom(zoomValue) },
            )
            ArrowPreference(
                title = stringResource(R.string.settings_custom_background_clear),
                onClick = onClear,
            )
        }
    }
}

@Composable
private fun MiuixBackgroundSlider(
    title: String,
    value: Float,
    display: String,
    range: ClosedFloatingPointRange<Float>,
    keyPoints: List<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    BasicComponent(
        title = title,
        endActions = {
            MiuixText(
                text = display,
                color = MiuixColorScheme.onSurfaceVariantActions,
                fontSize = MiuixTextStyles.body2.fontSize,
            )
        },
        bottomAction = {
            MiuixSlider(
                value = value,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = range,
                showKeyPoints = true,
                keyPoints = keyPoints,
                magnetThreshold = 0.01f,
                hapticEffect = MiuixSliderDefaults.SliderHapticEffect.Step,
            )
        },
    )
}

@Composable
fun BackgroundSettingsMaterialCard(
    state: SettingsUiState,
    actions: ColorPaletteScreenActions,
    onPick: () -> Unit,
    onClear: () -> Unit,
) {
    val hasBackground = state.customBackground.isNotBlank()
    var opacityValue by remember(state.customBackgroundOpacity) { mutableFloatStateOf(state.customBackgroundOpacity) }
    var offsetXValue by remember(state.customBackgroundOffsetX) { mutableFloatStateOf(state.customBackgroundOffsetX) }
    var offsetYValue by remember(state.customBackgroundOffsetY) { mutableFloatStateOf(state.customBackgroundOffsetY) }
    var zoomValue by remember(state.customBackgroundZoom) { mutableFloatStateOf(state.customBackgroundZoom) }

    TonalCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_custom_background),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            if (hasBackground) R.string.settings_custom_background_set
                            else R.string.settings_custom_background_none
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(onClick = onPick) {
                    Text(stringResource(if (hasBackground) R.string.background_pick_again else R.string.background_pick))
                }
            }

            if (hasBackground) {
                BackgroundPositionPreview(
                    path = state.customBackground,
                    opacity = opacityValue,
                    offsetX = offsetXValue,
                    offsetY = offsetYValue,
                    zoom = zoomValue,
                    onSetOffset = { x, y ->
                        offsetXValue = x
                        offsetYValue = y
                    },
                    onCommitOffset = { x, y ->
                        offsetXValue = x
                        offsetYValue = y
                        actions.onSetCustomBackgroundOffset(x, y)
                    },
                    modifier = Modifier.fillMaxWidth().height(170.dp),
                    outlineColor = MaterialTheme.colorScheme.onSurface,
                    accentColor = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.settings_background_preview_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                MaterialBackgroundSlider(
                    title = stringResource(R.string.settings_background_opacity),
                    value = opacityValue,
                    range = 0f..1f,
                    onValueChange = { opacityValue = it },
                    onValueChangeFinished = { actions.onSetCustomBackgroundOpacity(opacityValue) },
                )
                MaterialBackgroundSlider(
                    title = stringResource(R.string.settings_background_offset_x),
                    value = offsetXValue,
                    range = -1f..1f,
                    onValueChange = { offsetXValue = it },
                    onValueChangeFinished = { actions.onSetCustomBackgroundOffset(offsetXValue, offsetYValue) },
                )
                MaterialBackgroundSlider(
                    title = stringResource(R.string.settings_background_offset_y),
                    value = offsetYValue,
                    range = -1f..1f,
                    onValueChange = { offsetYValue = it },
                    onValueChangeFinished = { actions.onSetCustomBackgroundOffset(offsetXValue, offsetYValue) },
                )
                MaterialBackgroundSlider(
                    title = stringResource(R.string.settings_background_zoom),
                    value = zoomValue,
                    range = PREVIEW_MIN_ZOOM..PREVIEW_MAX_ZOOM,
                    onValueChange = { zoomValue = it },
                    onValueChangeFinished = { actions.onSetCustomBackgroundZoom(zoomValue) },
                )

                TextButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_custom_background_clear))
                }
            }
        }
    }
}

@Composable
private fun MaterialBackgroundSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val sliderState = rememberSliderState(value = value, trackRange = range)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${(sliderState.value * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        MaterialSlider(
            state = sliderState,
            onValueChange = { next ->
                sliderState.value = next
                onValueChange(next)
            },
            onValueChangeFinished = { onValueChangeFinished() },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
