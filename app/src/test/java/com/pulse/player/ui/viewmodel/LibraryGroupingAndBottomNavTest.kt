package com.pulse.player.ui.viewmodel

import com.pulse.player.playback.Track
import com.pulse.player.ui.screens.resolveBottomBarTabs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryGroupingAndBottomNavTest {

    private fun track(id: String, album: String, artist: String = "Artist") = Track(
        id = id,
        title = "Track $id",
        artist = artist,
        album = album,
        durationMs = 180_000L,
        uri = "content://media/$id",
        isFavorite = false
    )

    @Test
    fun buildAlbumItems_mergesCaseAndWhitespaceVariantsWithoutDuplicateKeys() {
        val tracks = listOf(
            track("1", "Night Drive", artist = "Synth"),
            track("2", " night drive ", artist = "Synth"),
            track("3", "", artist = "Indie"),
            track("4", "   ", artist = "Indie"),
            track("5", "Acoustic Echoes", artist = "Folk")
        )

        val albums = LibraryBrowserCoordinator.buildAlbumItems(tracks, EntitySortMode.NAME_ASC)

        assertEquals(3, albums.size)
        assertEquals(listOf("Acoustic Echoes", "Night Drive", "Unknown Album"), albums.map { it.name })
        assertEquals(2, albums.first { it.name == "Night Drive" }.count)
        assertEquals(2, albums.first { it.name == "Unknown Album" }.count)
        assertEquals(albums.size, albums.map { it.name }.toSet().size)
    }

    @Test
    fun tracksForAlbum_matchesCaseInsensitivelyAndUnknownAlbumFallback() {
        val tracks = listOf(
            track("1", "Aurora"),
            track("2", " aurora "),
            track("3", ""),
            track("4", "Other")
        )

        val auroraTracks = LibraryBrowserCoordinator.tracksForAlbum(tracks, "AURORA")
        assertEquals(listOf("1", "2"), auroraTracks.map { it.id })

        val unknownTracks = LibraryBrowserCoordinator.tracksForAlbum(tracks, "Unknown Album")
        assertEquals(listOf("3"), unknownTracks.map { it.id })
    }

    @Test
    fun resolveBottomBarTabs_respectsCustomOrderAndKeepsOverflowActiveTabVisible() {
        val customOrder = listOf("Songs", "Folders", "Albums", "Playlists", "For you", "Artists")

        val whenSongsActive = resolveBottomBarTabs(customOrder, activeTab = "Songs")
        assertEquals(listOf("Songs", "Folders", "Albums", "Playlists", "For you"), whenSongsActive)

        val whenArtistsActive = resolveBottomBarTabs(customOrder, activeTab = "Artists")
        assertEquals(5, whenArtistsActive.size)
        assertTrue(whenArtistsActive.contains("Artists"))
        assertEquals("Artists", whenArtistsActive.last())
    }

    @Test
    fun resolveBottomBarTabs_deduplicatesAndFallsBackWhenEmpty() {
        val dupes = resolveBottomBarTabs(listOf("Songs", "songs", "  ", "Albums"), activeTab = "Albums")
        assertEquals(listOf("Songs", "Albums"), dupes)

        val fallback = resolveBottomBarTabs(emptyList(), activeTab = "For you")
        assertEquals(5, fallback.size)
        assertEquals("For you", fallback.first())
    }
}
