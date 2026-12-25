package me.weishu.kernelsu.ui.util

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/** True while a custom background image is active (so page containers become transparent). */
val LocalHasCustomBackground = compositionLocalOf { false }

/** Loads a user-picked background image from its file path, or null when missing/unreadable. */
@Composable
fun rememberBackgroundBitmap(path: String): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path) {
        value = if (path.isBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path.removePrefix("file://"))
                if (!file.exists()) return@withContext null
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            }.getOrNull()
        }
    }
    return bitmap
}

/**
 * Covers the canvas with the background bitmap, then applies the user's crop focus.
 * [offsetX]/[offsetY] are in -1..1: -1 aligns the image's start edge, 1 its end edge.
 * [zoom] is an extra multiplier on top of the cover scale, so both axes can be panned.
 */
@Composable
fun CustomBackgroundLayer(
    path: String,
    modifier: Modifier = Modifier,
    opacity: Float = 1f,
    offsetX: Float = 0f,
    offsetY: Float = 0f,
    zoom: Float = 1f,
) {
    val bitmap = rememberBackgroundBitmap(path) ?: return
    Canvas(modifier = modifier) {
        val imageWidth = bitmap.width.toFloat()
        val imageHeight = bitmap.height.toFloat()
        if (imageWidth <= 0f || imageHeight <= 0f || size.width <= 0f || size.height <= 0f) return@Canvas
        val coverScale = max(size.width / imageWidth, size.height / imageHeight)
        val scale = coverScale * zoom.coerceIn(1f, 2.5f)
        val scaledWidth = imageWidth * scale
        val scaledHeight = imageHeight * scale
        val maxShiftX = (scaledWidth - size.width) / 2f
        val maxShiftY = (scaledHeight - size.height) / 2f
        val left = (size.width - scaledWidth) / 2f - offsetX.coerceIn(-1f, 1f) * maxShiftX
        val top = (size.height - scaledHeight) / 2f - offsetY.coerceIn(-1f, 1f) * maxShiftY
        drawImage(
            image = bitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(bitmap.width, bitmap.height),
            dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
            dstSize = IntSize(scaledWidth.roundToInt(), scaledHeight.roundToInt()),
            alpha = opacity.coerceIn(0f, 1f),
        )
    }
}
