package com.pulse.player.core.flags

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class CapabilitiesTest {

    private val eqUuid = UUID.fromString("0bed4300-ddd6-11db-8f34-0002a5d5c51b")
    private val bassUuid = UUID.fromString("0634f220-ddd4-11db-a0fc-0002a5d5c51b")
    private val presetReverbUuid = UUID.fromString("47382d60-ddd8-11db-bf3a-0002a5d5c51b")
    private val envReverbUuid = UUID.fromString("c2e5d5f0-94bd-4763-9cac-4e234d06839e")
    private val aecUuid = UUID.fromString("7b491460-8d4d-11e0-bd61-0002a5d5c51b")

    @Test
    fun `evaluateAudioFx returns Unsupported when HAL returns null`() {
        val state = Capabilities.evaluateAudioFx(
            availableTypes = null,
            targetType = eqUuid,
            label = "Hardware equalizer"
        )
        assertTrue(state is CapabilityState.Unsupported)
        assertFalse(state.isUsable)
    }

    @Test
    fun `evaluateAudioFx returns Unsupported when HAL reports empty effects`() {
        val state = Capabilities.evaluateAudioFx(
            availableTypes = emptySet(),
            targetType = bassUuid,
            label = "Bass boost"
        )
        assertTrue(state is CapabilityState.Unsupported)
        assertFalse(state.isUsable)
    }

    @Test
    fun `evaluateAudioFx returns Unsupported when target and alternate UUIDs are absent`() {
        val otherOnly = setOf(aecUuid)
        val state = Capabilities.evaluateAudioFx(
            availableTypes = otherOnly,
            targetType = presetReverbUuid,
            alternateType = envReverbUuid,
            label = "Reverb"
        )
        assertTrue(state is CapabilityState.Unsupported)
        assertFalse(state.isUsable)
        assertTrue((state as CapabilityState.Unsupported).reason.contains("Reverb"))
    }

    @Test
    fun `evaluateAudioFx returns Available when primary or alternate UUID is present`() {
        val primary = Capabilities.evaluateAudioFx(
            availableTypes = setOf(bassUuid),
            targetType = bassUuid,
            label = "Bass boost"
        )
        assertEquals(CapabilityState.Available, primary)
        assertTrue(primary.isUsable)

        val alternate = Capabilities.evaluateAudioFx(
            availableTypes = setOf(Capabilities.DYNAMICS_PROCESSING_UUID),
            targetType = eqUuid,
            alternateType = Capabilities.DYNAMICS_PROCESSING_UUID,
            label = "Hardware equalizer"
        )
        assertEquals(CapabilityState.Available, alternate)
        assertTrue(alternate.isUsable)
    }
}
