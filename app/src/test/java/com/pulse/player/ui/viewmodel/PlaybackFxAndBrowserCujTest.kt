package com.pulse.player.ui.viewmodel

import com.pulse.player.data.lyrics.Lrc
import com.pulse.player.data.lyrics.LrcLine
import com.pulse.player.data.settings.DeviceDspRule
import com.pulse.player.data.settings.ReplayGainMode
import com.pulse.player.data.settings.SoundProfile
import com.pulse.player.library.FolderTreeBuilder
import com.pulse.player.playback.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackFxAndBrowserCujTest {

    private val profiles = listOf(
        SoundProfile(id = "builtin_flat", name = "Flat", bandLevels = listOf(0, 0, 0, 0, 0), isBuiltIn = true),
        SoundProfile(id = "bt_car", name = "Car Punch", bandLevels = listOf(300, 150, 0, 150, 250)),
        SoundProfile(id = "dac_ref", name = "Studio Reference", bandLevels = listOf(0, 0, 0, 0, 0))
    )

    @Test
    fun deviceDspRuleResolver_switchesProfilesAndAppliesOverridesAcrossOutputs() {
        val btRule = DeviceDspRule(
            deviceKey = "bt:mazda-audio",
            profileId = "bt_car",
            crossfadeSecOverride = 4,
            replayGainModeOverride = ReplayGainMode.ALBUM,
            monoModeOverride = false,
            channelBalanceOverride = 0.25f
        )

        val action1 = DeviceDspRuleResolver.resolve(
            rule = btRule,
            allProfiles = profiles,
            activeProfileId = "builtin_flat"
        )
        assertNotNull(action1)
        assertEquals("bt_car", action1!!.profileToApply?.id)
        assertEquals(4, action1.crossfadeSec)
        assertEquals(ReplayGainMode.ALBUM, action1.replayGainMode)
        assertEquals(false, action1.monoMode)
        assertEquals(0.25f, action1.channelBalance!!, 0.001f)
        assertEquals(listOf("Car Punch", "CF 4s", "RG Album", "Stereo", "Bal R25%"), action1.summaryLabels)

        // Switching to same active profile skips re-applying profile but keeps explicit overrides
        val actionSameProfile = DeviceDspRuleResolver.resolve(
            rule = btRule,
            allProfiles = profiles,
            activeProfileId = "bt_car"
        )
        assertNull(actionSameProfile!!.profileToApply)
        assertEquals(listOf("CF 4s", "RG Album", "Stereo", "Bal R25%"), actionSameProfile.summaryLabels)

        // Switching to unmapped speaker yields null (keeps manual state untouched)
        assertNull(DeviceDspRuleResolver.resolve(null, profiles, "bt_car"))
    }

    @Test
    fun browserAndLyricsSyncCuj_artistSplitFolderTreeAndOffsetWorkflow() {
        val tracks = listOf(
            Track(
                id = "t1", uri = "u1", title = "Collab One", artist = "Daft Punk feat. Pharrell",
                album = "RAM", durationMs = 240_000L, isFavorite = true,
                folder = "/storage/emulated/0/Music/Electronic/RAM"
            ),
            Track(
                id = "t2", uri = "u2", title = "Thunder", artist = "AC/DC",
                album = "Back in Black", durationMs = 210_000L, isFavorite = false,
                folder = "/storage/emulated/0/Music/Rock"
            ),
            Track(
                id = "t3", uri = "u3", title = "Deep Mix", artist = "Four Tet",
                album = "Morning", durationMs = 500_000L, isFavorite = true,
                folder = "/storage/emulated/0/Music/Electronic"
            )
        )

        // Artist splitting CUJ preserves exceptions while expanding featured artists
        val daftTracks = LibraryBrowserCoordinator.tracksForArtist(
            tracks = tracks,
            artistName = "Daft Punk",
            splitEnabled = true,
            userExceptions = setOf("ac/dc")
        )
        assertEquals(listOf("t1"), daftTracks.map { it.id })

        val acdcTracks = LibraryBrowserCoordinator.tracksForArtist(
            tracks = tracks,
            artistName = "AC/DC",
            splitEnabled = true,
            userExceptions = setOf("ac/dc")
        )
        assertEquals(listOf("t2"), acdcTracks.map { it.id })

        // Recursive folder hierarchy CUJ
        val electronicRecursive = FolderTreeBuilder.tracksUnderFolder(
            tracks = tracks,
            folderPath = "/storage/emulated/0/Music/Electronic",
            recursive = true
        )
        assertEquals(listOf("t1", "t3"), electronicRecursive.map { it.id })

        // Tap-sync + offset nudge + active line lookup CUJ
        val rawSynced = listOf(
            LrcLine(timeMs = 10_000L, text = "Line A"),
            LrcLine(timeMs = 20_000L, text = "Line B")
        )
        val nudged = Lrc.applyPlaybackLeadOffset(rawSynced, playbackLeadOffsetMs = 2_000L)
        assertEquals(1, Lrc.activeIndex(nudged, posMs = 18_500L))
        assertTrue(Lrc.serialize(nudged).contains("[00:08.00]Line A"))
    }
}
