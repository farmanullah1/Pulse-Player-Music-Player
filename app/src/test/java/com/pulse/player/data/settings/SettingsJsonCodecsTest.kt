package com.pulse.player.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsJsonCodecsTest {

    @Test
    fun recentSearches_deduplicatesCaseInsensitivelyAndCapsAtEight() {
        var raw: String? = null
        val queries = listOf("jazz", "lofi", "ambient", "synth", "rock", "house", "techno", "dnb", "classical")
        queries.forEach { q ->
            raw = SettingsJsonCodecs.encodeRecentSearchAdded(raw, q)
        }
        val list = SettingsJsonCodecs.decodeRecentSearches(raw)
        assertEquals(8, list.size)
        assertEquals("classical", list.first())
        assertFalse(list.contains("jazz"))

        // Re-adding existing query in different case moves it to front without duplicates
        raw = SettingsJsonCodecs.encodeRecentSearchAdded(raw, "LOFI")
        val reordered = SettingsJsonCodecs.decodeRecentSearches(raw)
        assertEquals("LOFI", reordered.first())
        assertEquals(8, reordered.size)

        raw = SettingsJsonCodecs.encodeRecentSearchRemoved(raw, "lofi")
        assertFalse(SettingsJsonCodecs.decodeRecentSearches(raw).any { it.equals("lofi", ignoreCase = true) })
    }

    @Test
    fun soundProfiles_roundTripClampsValuesAndDeletesById() {
        val profile = SoundProfile(
            id = "studio_v1",
            name = "Studio Clarity",
            bandLevels = listOf(120, -40, 0, 180, 240),
            bassStrength = 400,
            virtualizerStrength = 250,
            reverbIndex = 3,
            speed = 1.15f,
            pitchSemitones = -2f,
            limiterEnabled = false,
            channelBalance = -0.25f,
            monoMode = true
        )
        val saved = SettingsJsonCodecs.encodeSoundProfileSaved(null, profile)
        val decoded = SettingsJsonCodecs.decodeSoundProfiles(saved)
        assertEquals(1, decoded.size)
        val first = decoded.first()
        assertEquals("studio_v1", first.id)
        assertEquals("Studio Clarity", first.name)
        assertEquals(listOf(120, -40, 0, 180, 240), first.bandLevels)
        assertEquals(400, first.bassStrength)
        assertEquals(250, first.virtualizerStrength)
        assertEquals(3, first.reverbIndex)
        assertEquals(1.15f, first.speed, 0.001f)
        assertEquals(-2f, first.pitchSemitones, 0.001f)
        assertFalse(first.limiterEnabled)
        assertEquals(-0.25f, first.channelBalance, 0.001f)
        assertTrue(first.monoMode)

        val deleted = SettingsJsonCodecs.encodeSoundProfileDeleted(saved, "studio_v1")
        assertTrue(SettingsJsonCodecs.decodeSoundProfiles(deleted).isEmpty())
    }

    @Test
    fun artistSplitExceptionsAndSortDecode_handleMalformedInputsSafely() {
        var excRaw: String? = null
        excRaw = SettingsJsonCodecs.encodeArtistSplitExceptionAdded(excRaw, "ac/dc")
        excRaw = SettingsJsonCodecs.encodeArtistSplitExceptionAdded(excRaw, "simon & garfunkel")
        val exceptions = SettingsJsonCodecs.decodeArtistSplitExceptions(excRaw)
        assertEquals(setOf("ac/dc", "simon & garfunkel"), exceptions)

        excRaw = SettingsJsonCodecs.encodeArtistSplitExceptionRemoved(excRaw, "ac/dc")
        assertEquals(setOf("simon & garfunkel"), SettingsJsonCodecs.decodeArtistSplitExceptions(excRaw))

        assertNull(SettingsJsonCodecs.decodeSortRaw("not-json"))
        val defaults = SettingsJsonCodecs.sortFor("Album_", null)
        assertEquals("album" to 1, defaults)
    }
}
