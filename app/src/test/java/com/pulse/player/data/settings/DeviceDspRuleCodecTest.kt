package com.pulse.player.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceDspRuleCodecTest {

    @Test
    fun roundTripPreservesAllOverridesIncludingChannelBalance() {
        val btRule = DeviceDspRule(
            deviceKey = "bt:sony-xm5",
            profileId = "custom_bass",
            crossfadeSecOverride = 6,
            replayGainModeOverride = ReplayGainMode.ALBUM,
            monoModeOverride = false,
            channelBalanceOverride = -0.35f
        )
        val usbRule = DeviceDspRule(
            deviceKey = "usb:fiio-ka11",
            profileId = null,
            crossfadeSecOverride = 0,
            replayGainModeOverride = ReplayGainMode.TRACK,
            monoModeOverride = true,
            channelBalanceOverride = 0.5f
        )

        val json1 = DeviceDspRuleCodec.applyRule(null, btRule)
        val json2 = DeviceDspRuleCodec.applyRule(json1, usbRule)
        val decoded = DeviceDspRuleCodec.decodeMap(json2)

        assertEquals(2, decoded.size)

        val decodedBt = decoded["bt:sony-xm5"]!!
        assertEquals("custom_bass", decodedBt.profileId)
        assertEquals(6, decodedBt.crossfadeSecOverride)
        assertEquals(ReplayGainMode.ALBUM, decodedBt.replayGainModeOverride)
        assertEquals(false, decodedBt.monoModeOverride)
        assertEquals(-0.35f, decodedBt.channelBalanceOverride!!, 0.001f)

        val decodedUsb = decoded["usb:fiio-ka11"]!!
        assertNull(decodedUsb.profileId)
        assertEquals(0, decodedUsb.crossfadeSecOverride)
        assertEquals(ReplayGainMode.TRACK, decodedUsb.replayGainModeOverride)
        assertEquals(true, decodedUsb.monoModeOverride)
        assertEquals(0.5f, decodedUsb.channelBalanceOverride!!, 0.001f)
    }

    @Test
    fun clampsOutOfRangeValuesAndRemovesEmptyRule() {
        val extreme = DeviceDspRule(
            deviceKey = "speaker:built-in",
            profileId = "builtin_flat",
            crossfadeSecOverride = 99,
            replayGainModeOverride = ReplayGainMode.OFF,
            monoModeOverride = false,
            channelBalanceOverride = -4.2f
        )

        val json = DeviceDspRuleCodec.applyRule("{}", extreme)
        val decoded = DeviceDspRuleCodec.decodeMap(json)["speaker:built-in"]!!
        assertEquals(12, decoded.crossfadeSecOverride)
        assertEquals(-1f, decoded.channelBalanceOverride!!, 0.001f)

        val clearedJson = DeviceDspRuleCodec.applyRule(
            json,
            DeviceDspRule(deviceKey = "speaker:built-in")
        )
        assertFalse(DeviceDspRuleCodec.decodeMap(clearedJson).containsKey("speaker:built-in"))
    }

    @Test
    fun decodeMapHandlesNullBlankAndMalformedJsonSafely() {
        assertTrue(DeviceDspRuleCodec.decodeMap(null).isEmpty())
        assertTrue(DeviceDspRuleCodec.decodeMap("   ").isEmpty())
        assertTrue(DeviceDspRuleCodec.decodeMap("{not-valid-json").isEmpty())

        val partial = DeviceDspRuleCodec.decodeMap(
            """{"bt:old":{"profileId":"warm","replayGainMode":"UNKNOWN_MODE"}}"""
        )
        val rule = partial["bt:old"]!!
        assertEquals("warm", rule.profileId)
        assertNull(rule.replayGainModeOverride)
        assertNull(rule.channelBalanceOverride)
    }
}
