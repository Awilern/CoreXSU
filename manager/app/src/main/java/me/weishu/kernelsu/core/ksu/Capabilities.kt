package me.weishu.kernelsu.core.ksu

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.Natives

/**
 * Process-wide cache of [computeFullFeatured].
 *
 * [read] never blocks: while the value is unknown it returns false and starts a single
 * background computation. [refresh] recomputes off the caller's thread and updates the
 * Compose-observable state, so a false -> true transition recomposes readers of [read].
 */
internal class FullFeaturedCache(
    private val compute: () -> Boolean,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val lock = Any()
    private val state = mutableStateOf<Boolean?>(null)
    private var generation = 0L
    private var inFlight = false

    /** For tests: null means the cache has not resolved a value yet. */
    internal val currentValue: Boolean?
        get() = state.value

    fun read(): Boolean {
        val cached = state.value
        if (cached != null) return cached
        triggerIfNeeded()
        return false
    }

    private fun triggerIfNeeded() {
        val gen = synchronized(lock) {
            if (state.value != null || inFlight) return
            inFlight = true
            ++generation
            generation
        }
        scope.launch {
            try {
                computeAndPublish(gen)
            } catch (e: CancellationException) {
                synchronized(lock) { if (gen == generation) inFlight = false }
                throw e
            }
        }
    }

    suspend fun refresh(): Boolean {
        val gen = synchronized(lock) {
            inFlight = true
            ++generation
            generation
        }
        return try {
            withContext(Dispatchers.IO) { computeAndPublish(gen) }
        } catch (e: CancellationException) {
            synchronized(lock) { if (gen == generation) inFlight = false }
            throw e
        }
    }

    fun invalidate() {
        synchronized(lock) {
            ++generation
            inFlight = false
            publish(null)
        }
    }

    private fun computeAndPublish(gen: Long): Boolean {
        val result = runCatching { compute() }.getOrDefault(false)
        synchronized(lock) {
            if (gen == generation) {
                inFlight = false
                publish(result)
            }
        }
        return result
    }

    private fun publish(value: Boolean?) {
        Snapshot.withMutableSnapshot { state.value = value }
    }
}

private val fullFeaturedCache = FullFeaturedCache(compute = ::computeFullFeatured)

/** Whether the kernel, manager and root shell are all available. Never blocks the caller. */
fun isFullFeatured(): Boolean = fullFeaturedCache.read()

/** Recomputes full-featured capability on [Dispatchers.IO] and updates the cache. */
suspend fun refreshFullFeatured(): Boolean = fullFeaturedCache.refresh()

/** Drops the cached value; the next [isFullFeatured] call recomputes in the background. */
fun invalidateFullFeaturedCache() {
    fullFeaturedCache.invalidate()
}

private fun computeFullFeatured(): Boolean {
    if (!Natives.isManager) return false
    if (Natives.kernelUAPIVersion != Natives.managerUAPIVersion) return false
    return rootAvailable()
}
