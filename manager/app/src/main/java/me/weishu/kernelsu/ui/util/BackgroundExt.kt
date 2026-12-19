package me.weishu.kernelsu.ui.util

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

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

/** Full-size background layer; renders nothing when the path is empty or unreadable. */
@Composable
fun CustomBackgroundLayer(path: String, modifier: Modifier = Modifier) {
    val bitmap = rememberBackgroundBitmap(path) ?: return
    Box(modifier = modifier) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
