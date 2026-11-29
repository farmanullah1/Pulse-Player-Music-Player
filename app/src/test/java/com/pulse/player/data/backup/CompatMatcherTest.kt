package com.pulse.player.data.backup

import com.pulse.player.data.db.TrackEntity
import com.pulse.player.data.scan.norm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatMatcherTest {

    private fun track(
        id: String,
        title: String,
        artist: String,
        album: String,
        dataPath: String
    ) = TrackEntity(
        id = id,
        uri = "content://media/external/audio/media/$id",
        displayName = "$title.mp3",
        title = title,
        artist = artist,
        album = album,
        albumArtist = artist,
        durationMs = 200_000L,
        sizeBytes = 5_000_000L,
        mimeType = "audio/mpeg",
        folderPath = "/Music",
        dateAddedMs = 1000L,
        dateModifiedMs = 1000L,
        trackNumber = 1,
        year = 2024,
        normTitle = norm(title),
        normArtist = norm(artist),
        normAlbum = norm(album),
        dataPath = dataPath,
        available = true
    )

    @Test
    fun libraryIndexHandlesBlankDataPathSafelyAndResolvesByMetadata() {
        val blankPathTrack = track(
            id = "saf:1",
            title = "Midnight Echo",
            artist = "Nova",
            album = "Afterglow",
            dataPath = ""
        )
        val validPathTrack = track(
            id = "ms:2",
            title = "Solar Flare",
            artist = "Orbit",
            album = "Horizon",
            dataPath = "/storage/emulated/0/Music/Orbit/Solar Flare.mp3"
        )

        val index = LibraryIndex(listOf(blankPathTrack, validPathTrack))

        val hitByMeta = index.resolve(
            srcPath = "/storage/sdcard1/UnknownFolder/other_name.mp3",
            tag = SrcTag(
                path = "",
                title = "Midnight Echo",
                artist = "Nova",
                album = "Afterglow"
            )
        )
        assertTrue(hitByMeta is Resolve.Hit)
        assertEquals("saf:1", (hitByMeta as Resolve.Hit).track.id)
        assertEquals(4, hitByMeta.tier)

        val hitByPath = index.resolve(
            srcPath = "/storage/emulated/0/Music/Orbit/Solar Flare.mp3",
            tag = null
        )
        assertTrue(hitByPath is Resolve.Hit)
        assertEquals("ms:2", (hitByPath as Resolve.Hit).track.id)
        assertEquals(1, hitByPath.tier)
    }
}
