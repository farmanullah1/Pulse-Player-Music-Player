package com.pulse.player.data

import com.pulse.player.playback.AudioFx
import com.pulse.player.playback.FakeSharedPreferences
import com.pulse.player.playback.SessionTracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneId
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@OptIn(ExperimentalCoroutinesApi::class)
class StabilityAndConcurrencyTest {

    @Before
    fun setUp() {
        ErrorDispatcher.clearLog()
        AudioFx.release()
    }

    @Test
    fun errorDispatcher_handlesConcurrentWritesWithoutExceptions() {
        val threadCount = 6
        val postsPerThread = 35
        val pool = Executors.newFixedThreadPool(threadCount)
        val start = CountDownLatch(1)
        val done = CountDownLatch(threadCount)
        val failure = AtomicReference<Throwable?>(null)

        repeat(threadCount) { t ->
            pool.execute {
                try {
                    start.await(5, TimeUnit.SECONDS)
                    repeat(postsPerThread) { i ->
                        ErrorDispatcher.post(
                            category = ErrorCategory.PLAYBACK,
                            title = "Err-$t-$i",
                            message = "Concurrent diagnostic message $i"
                        )
                        // Interleave reads while other threads mutate
                        ErrorDispatcher.recentErrors.value.size
                    }
                } catch (e: Throwable) {
                    failure.compareAndSet(null, e)
                } finally {
                    done.countDown()
                }
            }
        }

        start.countDown()
        assertTrue("Worker threads timed out", done.await(10, TimeUnit.SECONDS))
        pool.shutdownNow()

        assertEquals(null, failure.get())
        assertEquals(80, ErrorDispatcher.recentErrors.value.size)
    }

    @Test
    fun audioFx_unattachedCallsDoNotCrashOrEmitUserErrors() {
        AudioFx.release()
        AudioFx.attach(0)
        AudioFx.setEnabled(true)
        AudioFx.setBand(0, 300)
        AudioFx.applyPreset("Rock")
        AudioFx.setBass(500)
        AudioFx.setVirtualizer(400)
        AudioFx.setReverb(1)
        AudioFx.setChannelBalance(0.25f)
        AudioFx.setMonoMode(true)
        AudioFx.setLimiterEnabled(true)

        val status = AudioFx.status.value
        assertEquals(0, status.sessionId)
        assertFalse(status.eqSupported)
        assertTrue(ErrorDispatcher.recentErrors.value.isEmpty())
    }

    @Test
    fun sessionTracker_handlesRapidLifecycleTransitionsSafely() = runTest {
        val events = mutableListOf<com.pulse.player.data.db.PlayEventEntity>()
        var elapsed = 1_000L
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val tracker = SessionTracker(
            prefs = FakeSharedPreferences(),
            zone = { ZoneId.of("UTC") },
            elapsedClock = { elapsed },
            wallClock = { 1700000000000L },
            scope = TestScope(dispatcher),
            eventWriter = { events.add(it) }
        )

        tracker.onTrackStarted("track_1", dur = 90_000L, playing = true, speed = 1f)
        elapsed += 12_000L
        tracker.onPlayingChanged(false, 1f)
        elapsed += 5_000L
        tracker.onTrackStarted("track_2", dur = 90_000L, playing = true, speed = 1.25f)
        elapsed += 15_000L
        tracker.onTrackLeft(userAction = false)

        assertEquals(2, events.size)
        assertEquals("track_1", events[0].trackId)
        assertEquals(12_000L, events[0].listenedMs)
        assertEquals("track_2", events[1].trackId)
        assertEquals(15_000L, events[1].listenedMs)
    }
}
