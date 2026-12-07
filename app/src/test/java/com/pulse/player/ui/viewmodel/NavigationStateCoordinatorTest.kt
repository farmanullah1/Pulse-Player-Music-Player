package com.pulse.player.ui.viewmodel

import com.pulse.player.playback.Track
import com.pulse.player.ui.screens.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationStateCoordinatorTest {

    private fun sampleTrack(id: String) = Track(
        id = id,
        title = "Song $id",
        artist = "Artist",
        album = "Album",
        durationMs = 180_000L,
        uri = "content://media/$id",
        isFavorite = false
    )

    @Test
    fun `go and back manage navigation stack cleanly`() {
        val nav = NavigationStateCoordinator(
            currentPlayingTrack = { sampleTrack("now") },
            allTrackIds = { listOf("1", "2", "3") }
        )

        assertTrue(nav.screen.value is Screen.Home)
        assertFalse(nav.back())

        nav.go(Screen.Search)
        assertEquals(Screen.Search, nav.screen.value)
        assertTrue(nav.navForward.value)

        nav.go(Screen.Equalizer)
        assertEquals(Screen.Equalizer, nav.screen.value)

        // Duplicate top push is ignored
        nav.go(Screen.Equalizer)
        assertTrue(nav.back())
        assertEquals(Screen.Search, nav.screen.value)
        assertFalse(nav.navForward.value)

        assertTrue(nav.back())
        assertEquals(Screen.Home, nav.screen.value)
        assertFalse(nav.back())
    }

    @Test
    fun `selecting home tab returns to home and clears now playing`() {
        val nav = NavigationStateCoordinator(
            currentPlayingTrack = { null },
            allTrackIds = { emptyList() }
        )

        nav.go(Screen.Settings)
        nav.openNowPlaying()
        assertTrue(nav.nowPlayingOpen.value)

        nav.selectHomeTab("Playlists")
        assertEquals("Playlists", nav.activeHomeTab.value)
        assertEquals(Screen.Home, nav.screen.value)
        assertFalse(nav.nowPlayingOpen.value)
    }

    @Test
    fun `selection mode toggles and clears selected ids`() {
        val nav = NavigationStateCoordinator(
            currentPlayingTrack = { sampleTrack("active") },
            allTrackIds = { listOf("a", "b", "c") }
        )

        assertFalse(nav.selectMode.value)
        nav.toggleSelect("a")
        assertTrue(nav.selectMode.value)
        assertEquals(setOf("a"), nav.selected.value)

        nav.selectAll()
        assertEquals(setOf("a", "b", "c"), nav.selected.value)

        nav.openBatchAddToPlaylist()
        assertEquals(setOf("a", "b", "c"), nav.batchAddToPlaylistOpen.value?.toSet())

        nav.clearSelect()
        assertFalse(nav.selectMode.value)
        assertTrue(nav.selected.value.isEmpty())

        nav.openAddToPlaylist()
        assertEquals("active", nav.addToPlaylistOpen.value?.id)
        nav.closeAddToPlaylist()
        assertNull(nav.addToPlaylistOpen.value)
        assertNotNull(nav.lazyListStateFor("songs"))
    }

    @Test
    fun `output route sheet and driving mode manage modal state cleanly`() {
        val nav = NavigationStateCoordinator(
            currentPlayingTrack = { sampleTrack("active") },
            allTrackIds = { emptyList() }
        )

        assertFalse(nav.outputRouteSheetOpen.value)
        nav.openOutputRouteSheet()
        assertTrue(nav.outputRouteSheetOpen.value)
        nav.closeOutputRouteSheet()
        assertFalse(nav.outputRouteSheetOpen.value)

        nav.openNowPlaying()
        assertTrue(nav.nowPlayingOpen.value)
        nav.openDrivingMode()
        assertFalse(nav.nowPlayingOpen.value)
        assertTrue(nav.drivingModeOpen.value)
        nav.closeDrivingMode()
        assertFalse(nav.drivingModeOpen.value)
    }

    @Test
    fun `navigating or switching home tab clears selection and open overlays`() {
        val nav = NavigationStateCoordinator(
            currentPlayingTrack = { sampleTrack("active") },
            allTrackIds = { listOf("a", "b") }
        )

        nav.toggleSelect("a")
        nav.openQueue()
        nav.openSortFilterSheet()
        assertTrue(nav.selectMode.value)
        assertTrue(nav.queueOpen.value)
        assertTrue(nav.sortFilterSheetOpen.value)

        nav.go(Screen.Settings)
        assertFalse(nav.selectMode.value)
        assertTrue(nav.selected.value.isEmpty())
        assertFalse(nav.queueOpen.value)
        assertFalse(nav.sortFilterSheetOpen.value)
    }
}
