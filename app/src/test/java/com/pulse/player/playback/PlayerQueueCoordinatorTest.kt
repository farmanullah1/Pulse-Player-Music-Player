package com.pulse.player.playback

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerQueueCoordinatorTest {

    private fun track(id: String) = Track(
        id = id,
        uri = "file:///music/$id.mp3",
        title = "Title $id",
        artist = "Artist $id",
        album = "Album $id",
        durationMs = 180_000L,
        isFavorite = false
    )

    @Test
    fun removeCurrentTrackUpdatesQueueAndAdvancesUiMetadata() = runTest {
        val state = MutableStateFlow(PlaybackUiState())
        var snapshotSaves = 0
        val coordinator = PlayerQueueCoordinator(
            scope = this,
            stateFlow = state,
            controllerProvider = { null },
            scheduleSnapshotSave = { snapshotSaves++ },
            updateTicker = {},
            computeDispatcher = StandardTestDispatcher(testScheduler)
        )

        val tracks = listOf(track("t1"), track("t2"), track("t3"))
        coordinator.playQueue(tracks, startIdx = 0, shuffle = false)
        advanceUntilIdle()

        assertEquals("t1", state.value.mediaId)
        assertEquals(3, state.value.queueSize)

        coordinator.removeTrackIds(setOf("t1"))

        assertEquals(listOf("t2", "t3"), coordinator.queue.value.map { it.id })
        assertEquals("t2", state.value.mediaId)
        assertEquals("Title t2", state.value.title)
        assertEquals(0, state.value.index)
        assertEquals(2, state.value.queueSize)
        assertTrue(snapshotSaves >= 2)
    }

    @Test
    fun removeAllTracksClearsQueueAndResetsPlaybackUiState() = runTest {
        val state = MutableStateFlow(PlaybackUiState(isPlaying = true, playWhenReady = true))
        val coordinator = PlayerQueueCoordinator(
            scope = this,
            stateFlow = state,
            controllerProvider = { null },
            scheduleSnapshotSave = {},
            updateTicker = {},
            computeDispatcher = StandardTestDispatcher(testScheduler)
        )

        coordinator.playQueue(listOf(track("t1"), track("t2")), startIdx = 0, shuffle = false)
        advanceUntilIdle()

        coordinator.removeTrackIds(setOf("t1", "t2"))

        assertTrue(coordinator.queue.value.isEmpty())
        assertNull(state.value.mediaId)
        assertEquals("", state.value.title)
        assertEquals(-1, state.value.index)
        assertEquals(0, state.value.queueSize)
        assertEquals(false, state.value.isPlaying)
    }

    @Test
    fun coldStartPlaybackBuffersPendingOpUntilControllerConnects() = runTest {
        val state = MutableStateFlow(PlaybackUiState())
        val coordinator = PlayerQueueCoordinator(
            scope = this,
            stateFlow = state,
            controllerProvider = { null },
            scheduleSnapshotSave = {},
            updateTicker = {},
            computeDispatcher = StandardTestDispatcher(testScheduler)
        )

        coordinator.playTrack(track("cold_1"))
        assertTrue(coordinator.hasPendingOp())
        assertEquals("cold_1", state.value.mediaId)

        coordinator.playQueue(listOf(track("q1"), track("q2")), startIdx = 1, shuffle = false)
        advanceUntilIdle()
        assertTrue(coordinator.hasPendingOp())
        assertEquals("q2", state.value.mediaId)
        assertEquals(1, state.value.index)
    }
}
