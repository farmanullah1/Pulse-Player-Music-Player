package com.pulse.player.playback

import com.pulse.player.data.settings.ListeningMode
import com.pulse.player.data.settings.ListeningModeController
import com.pulse.player.data.settings.ListeningModeSnapshot
import com.pulse.player.ui.components.CollageSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AtmosphereFeaturesTest {

    @Before
    fun setUp() {
        ListeningModeController.resetForTest()
    }

    @Test
    fun ambientMath_clampsLevelsAndHandlesNonFinite() {
        assertEquals(0f, AmbientMixerMath.clampLevel(-0.5f), 0.0001f)
        assertEquals(1f, AmbientMixerMath.clampLevel(2.5f), 0.0001f)
        assertEquals(0.42f, AmbientMixerMath.clampLevel(0.42f), 0.0001f)
        assertEquals(0f, AmbientMixerMath.clampLevel(Float.NaN), 0.0001f)
        assertEquals(0f, AmbientMixerMath.clampLevel(Float.POSITIVE_INFINITY), 0.0001f)
    }

    @Test
    fun ambientMath_hasAnyLevelAndAudibilityRespectSyncWithMusic() {
        assertFalse(AmbientMixerMath.hasAnyLevel(0f, 0f, 0.001f, 0f))
        assertTrue(AmbientMixerMath.hasAnyLevel(0f, 0.25f, 0f, 0f))

        val unsynced = AmbientMixerState(masterEnabled = true, syncWithMusic = false, rain = 0.4f)
        assertTrue(AmbientMixerMath.isAudible(unsynced, isMusicPlaying = false))

        val synced = AmbientMixerState(masterEnabled = true, syncWithMusic = true, rain = 0.4f)
        assertFalse(AmbientMixerMath.isAudible(synced, isMusicPlaying = false))
        assertTrue(AmbientMixerMath.isAudible(synced, isMusicPlaying = true))

        val muted = AmbientMixerState(masterEnabled = false, syncWithMusic = false, rain = 0.8f)
        assertFalse(AmbientMixerMath.isAudible(muted, isMusicPlaying = true))
    }

    @Test
    fun ambientMath_softClampPcmAndStepBrownStayInRange() {
        assertEquals((0.98f * Short.MAX_VALUE).toInt().toShort(), AmbientMixerMath.softClampPcm(5f))
        assertEquals((-0.98f * Short.MAX_VALUE).toInt().toShort(), AmbientMixerMath.softClampPcm(-5f))
        assertEquals(0.toShort(), AmbientMixerMath.softClampPcm(0f))

        var brown = 0f
        repeat(200) {
            brown = AmbientMixerMath.stepBrown(brown, 1f)
        }
        assertTrue(brown in -1f..1f)
        assertTrue(brown > 0.5f)
    }

    @Test
    fun listeningModeController_togglesSwitchesAndRevertsCleanly() {
        val baseline = ListeningModeSnapshot(
            ambientMaster = false,
            ambientRain = 0f,
            ambientVinyl = 0.1f,
            ambientBrown = 0f,
            ambientOcean = 0f,
            crossfadeSeconds = 1,
            skinId = "aurora"
        )

        val (firstState, firstRestore) = ListeningModeController.toggle(ListeningMode.FOCUS, baseline)
        assertEquals(ListeningMode.FOCUS, firstState.activeMode)
        assertEquals(baseline, firstState.previousSnapshot)
        assertNull(firstRestore)

        val changedWhileActive = baseline.copy(crossfadeSeconds = 3, ambientBrown = 0.48f)
        val (secondState, secondRestore) = ListeningModeController.toggle(ListeningMode.SLEEP, changedWhileActive)
        assertEquals(ListeningMode.SLEEP, secondState.activeMode)
        // Switching modes preserves the original pre-mode baseline snapshot
        assertEquals(baseline, secondState.previousSnapshot)
        assertNull(secondRestore)

        val (offState, offRestore) = ListeningModeController.toggle(ListeningMode.SLEEP, changedWhileActive)
        assertNull(offState.activeMode)
        assertNull(offState.previousSnapshot)
        assertEquals(baseline, offRestore)

        ListeningModeController.toggle(ListeningMode.GYM, baseline)
        val reverted = ListeningModeController.revert()
        assertNotNull(reverted)
        assertEquals(baseline, reverted)
        assertNull(ListeningModeController.state.value.activeMode)
    }

    @Test
    fun collageSelection_filtersBlanksDeduplicatesAndCapsAtFour() {
        assertEquals(emptyList<String>(), CollageSelection.pickDistinctUris(emptyList()))
        assertEquals(emptyList<String>(), CollageSelection.pickDistinctUris(listOf("", "   ")))

        val input = listOf(
            "uri://a",
            " ",
            "uri://b",
            "uri://a",
            "uri://c",
            "uri://d",
            "uri://e"
        )
        assertEquals(
            listOf("uri://a", "uri://b", "uri://c", "uri://d"),
            CollageSelection.pickDistinctUris(input)
        )
    }
}
