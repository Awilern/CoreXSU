package me.weishu.kernelsu.core.ksu

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class CapabilitiesTest {

    private fun newScope() = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private fun awaitUntil(timeoutMs: Long = 5_000, condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
        while (!condition()) {
            if (System.nanoTime() > deadline) throw AssertionError("condition not met in ${timeoutMs}ms")
            Thread.sleep(5)
        }
    }

    @Test
    fun unknownReturnsFalseWithoutBlockingAndComputesInBackground() {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val cache = FullFeaturedCache(
            compute = {
                started.countDown()
                release.await(5, TimeUnit.SECONDS)
                true
            },
            scope = newScope(),
        )

        val begin = System.nanoTime()
        assertFalse(cache.read())
        val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - begin)
        assertTrue("read() blocked for ${elapsedMs}ms", elapsedMs < 1_000)
        assertTrue(started.await(2, TimeUnit.SECONDS))
        assertNull(cache.currentValue)

        // Repeated reads while unknown must not queue another computation.
        assertFalse(cache.read())

        release.countDown()
        awaitUntil { cache.currentValue == true }
        assertTrue(cache.read())
    }

    @Test
    fun cachedFalseIsReturnedWithoutRecomputing() = runBlocking {
        val calls = AtomicInteger(0)
        val cache = FullFeaturedCache(
            compute = {
                calls.incrementAndGet()
                false
            },
            scope = newScope(),
        )
        assertFalse(cache.refresh())
        assertEquals(1, calls.get())
        assertFalse(cache.read())
        assertFalse(cache.read())
        assertEquals(1, calls.get())
        assertEquals(false, cache.currentValue)
    }

    @Test
    fun cachedTrueIsReturnedWithoutRecomputing() = runBlocking {
        val calls = AtomicInteger(0)
        val cache = FullFeaturedCache(
            compute = {
                calls.incrementAndGet()
                true
            },
            scope = newScope(),
        )
        assertTrue(cache.refresh())
        assertEquals(1, calls.get())
        assertTrue(cache.read())
        assertEquals(1, calls.get())
        assertEquals(true, cache.currentValue)
    }

    @Test
    fun invalidateClearsCacheAndNextReadRecomputes() = runBlocking {
        val calls = AtomicInteger(0)
        val cache = FullFeaturedCache(
            compute = {
                // First computation: full featured; after invalidation: no root.
                calls.incrementAndGet() == 1
            },
            scope = newScope(),
        )

        assertTrue(cache.refresh())
        assertEquals(true, cache.currentValue)

        cache.invalidate()
        assertNull(cache.currentValue)

        // Unknown again: non-blocking false, background recomputation is triggered.
        assertFalse(cache.read())
        awaitUntil { cache.currentValue == false }
        assertEquals(2, calls.get())
        assertFalse(cache.read())
        assertEquals(2, calls.get())
    }

    @Test
    fun refreshRecomputesEvenWhenCached() = runBlocking {
        val calls = AtomicInteger(0)
        val cache = FullFeaturedCache(
            compute = {
                calls.incrementAndGet() == 2
            },
            scope = newScope(),
        )

        assertFalse(cache.refresh())
        assertFalse(cache.read())
        // Root granted later: an explicit refresh flips the cached value.
        assertTrue(cache.refresh())
        assertTrue(cache.read())
        assertEquals(2, calls.get())
    }

    @Test
    fun staleBackgroundResultDoesNotOverwriteNewerRefresh() = runBlocking {
        val firstStarted = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val calls = AtomicInteger(0)
        val cache = FullFeaturedCache(
            compute = {
                if (calls.incrementAndGet() == 1) {
                    firstStarted.countDown()
                    releaseFirst.await(5, TimeUnit.SECONDS)
                    false
                } else {
                    true
                }
            },
            scope = newScope(),
        )

        // Triggers the slow first computation in the background.
        assertFalse(cache.read())
        assertTrue(firstStarted.await(2, TimeUnit.SECONDS))

        // A newer refresh wins and completes first.
        assertTrue(cache.refresh())
        assertEquals(true, cache.currentValue)

        // The stale computation finishes later and must not clobber the newer value.
        releaseFirst.countDown()
        Thread.sleep(200)
        assertEquals(true, cache.currentValue)
        assertTrue(cache.read())
    }
}
