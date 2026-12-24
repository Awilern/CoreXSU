package me.weishu.kernelsu.ui.util

import me.weishu.kernelsu.core.ksu.flashModule

import me.weishu.kernelsu.core.ksu.toggleModule

import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.ksuApp
import java.io.File

/**
 * Installs/enables the bundled LSPosed framework (ZygiskNext + LSPosed module zips).
 */
object LspManager {
    private const val TAG = "LspManager"
    private const val ASSET_DIR = "lsp"
    private const val ZYGISK_MODULE_ID = "zygisksu"
    private const val LSPOSED_MODULE_ID = "zygisk_lsposed"

    fun bundledModules(): List<String> =
        ksuApp.assets.list(ASSET_DIR).orEmpty().filter { it.endsWith(".zip") }.sorted()

    private fun moduleInstalled(id: String): Boolean = File("/data/adb/modules/$id/module.prop").exists()

    /** Enable both bundled modules; installs missing ones from assets first. Needs root. */
    suspend fun enable(onOutput: (String) -> Unit = {}): Boolean = withContext(Dispatchers.IO) {
        var ok = true
        if (!moduleInstalled(ZYGISK_MODULE_ID)) {
            ok = installModule("Zygisk-Next", onOutput) && ok
        }
        if (!moduleInstalled(LSPOSED_MODULE_ID)) {
            ok = installModule("LSPosed", onOutput) && ok
        }
        // Enable after installation: ksud install activates modules by default, but be explicit.
        toggleModule(ZYGISK_MODULE_ID, true)
        toggleModule(LSPOSED_MODULE_ID, true)
        ok
    }

    /** Disable both modules (keeps them installed so they can be re-enabled instantly). */
    fun disable(): Boolean {
        var ok = true
        if (moduleInstalled(ZYGISK_MODULE_ID)) ok = toggleModule(ZYGISK_MODULE_ID, false) && ok
        if (moduleInstalled(LSPOSED_MODULE_ID)) ok = toggleModule(LSPOSED_MODULE_ID, false) && ok
        return ok
    }

    private suspend fun installModule(namePart: String, onOutput: (String) -> Unit): Boolean {
        val zipName = bundledModules().firstOrNull { it.contains(namePart, ignoreCase = true) }
            ?: bundledModules().firstOrNull {
                if (namePart == "LSPosed") it.contains("LSPosed", true) else it.contains("Zygisk", true)
            }
            ?: return false
        val cached = File(ksuApp.cacheDir, zipName)
        ksuApp.assets.open("$ASSET_DIR/$zipName").use { input ->
            cached.outputStream().use { output -> input.copyTo(output) }
        }
        val result = flashModule(
            Uri.fromFile(cached),
            onStdout = { onOutput(it) },
            onStderr = { onOutput(it) },
        )
        Log.i(TAG, "install $zipName -> code=${result.code} err=${result.err}")
        cached.delete()
        return result.code == 0
    }
}
