package com.pulse.player.net

import com.pulse.player.ui.viewmodel.ArtworkGenState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NanoBananaArtworkTest {

    @Test
    fun offlineGateway_rejectsArtworkGeneration() = runTest {
        val gateway = OfflineNetworkGateway()
        val result = gateway.generateArtwork(
            prompt = "Obsidian & liquid amber soundwaves",
            aspectRatio = "1:1",
            apiKey = "test-key"
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnsupportedOperationException)
    }

    @Test
    fun generatedArtworkResult_equalityUsesByteContent() {
        val a = GeneratedArtworkResult(byteArrayOf(1, 2, 3), "image/png", "gemini-3.1-flash-image-preview")
        val b = GeneratedArtworkResult(byteArrayOf(1, 2, 3), "image/png", "gemini-3.1-flash-image-preview")
        val c = GeneratedArtworkResult(byteArrayOf(1, 2, 4), "image/png", "gemini-3.1-flash-image-preview")

        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, c)
    }

    @Test
    fun artworkGenState_tracksTargetsDistinctly() {
        val generating = ArtworkGenState.Generating(targetId = "track_42", label = "Designing cover art…")
        val success = ArtworkGenState.Success(targetId = "studio_wallpaper", modelUsed = "gemini-3.1-flash-image-preview")
        val error = ArtworkGenState.Error(targetId = "track_42", message = "Missing API key")

        assertEquals("track_42", generating.targetId)
        assertEquals("studio_wallpaper", success.targetId)
        assertEquals("Missing API key", error.message)
    }
}
