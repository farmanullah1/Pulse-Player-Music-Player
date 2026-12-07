package com.pulse.player.ui.viewmodel

import com.pulse.player.data.settings.DeviceDspRule
import com.pulse.player.data.settings.ReplayGainMode
import com.pulse.player.data.settings.SoundProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackFxDeviceRuleTest {

    private val profiles = listOf(
        SoundProfile(id = "builtin_flat", name = "Flat", bandLevels = listOf(0, 0, 0, 0, 0), isBuiltIn = true),
        SoundProfile(id = "bt_car", name = "Car Punch", bandLevels = listOf(300, 100, 0, 100, 200), bassStrength = 450)
    )

    @Test
    fun resolveDeviceDspPlan_appliesAllOverridesAndClampsBalanceAndCrossfade() {
        val rule = DeviceDspRule(
            deviceKey = "bt:mazda-cx5",
            profileId = "bt_car",
            crossfadeSecOverride = 20,
            replayGainModeOverride = ReplayGainMode.ALBUM,
            monoModeOverride = false,
            channelBalanceOverride = 1.6f
        )

        val plan = PlaybackFxCoordinator.resolveDeviceDspPlan(
            rule = rule,
            allProfiles = profiles,
            activeProfileId = "builtin_flat"
        )

        assertEquals("bt_car", plan.profileToApply?.id)
        assertEquals(12, plan.crossfadeSec)
        assertEquals(ReplayGainMode.ALBUM, plan.replayGainMode)
        assertEquals(false, plan.monoMode)
        assertEquals(1.0f, plan.channelBalance!!, 0.001f)
        assertEquals(
            listOf("Car Punch", "CF 12s", "RG Album", "Stereo", "Bal R100%"),
            plan.summaryLabels
        )
    }

    @Test
    fun resolveDeviceDspPlan_skipsAlreadyActiveProfileAndFormatsLeftAndCenterBalance() {
        val leftRule = DeviceDspRule(
            deviceKey = "wired:earbud",
            profileId = "bt_car",
            monoModeOverride = true,
            channelBalanceOverride = -0.45f
        )

        val plan = PlaybackFxCoordinator.resolveDeviceDspPlan(
            rule = leftRule,
            allProfiles = profiles,
            activeProfileId = "bt_car"
        )

        assertNull(plan.profileToApply)
        assertNull(plan.crossfadeSec)
        assertNull(plan.replayGainMode)
        assertEquals(true, plan.monoMode)
        assertEquals(-0.45f, plan.channelBalance!!, 0.001f)
        assertEquals(listOf("Mono", "Bal L45%"), plan.summaryLabels)

        val missingProfilePlan = PlaybackFxCoordinator.resolveDeviceDspPlan(
            rule = DeviceDspRule(deviceKey = "usb:dac", profileId = "deleted_profile", channelBalanceOverride = 0.01f),
            allProfiles = profiles,
            activeProfileId = "builtin_flat"
        )
        assertNull(missingProfilePlan.profileToApply)
        assertEquals(listOf("Bal Center"), missingProfilePlan.summaryLabels)

        val emptyPlan = PlaybackFxCoordinator.resolveDeviceDspPlan(
            rule = DeviceDspRule(deviceKey = "speaker"),
            allProfiles = profiles,
            activeProfileId = "builtin_flat"
        )
        assertTrue(emptyPlan.summaryLabels.isEmpty())
    }

    @Test
    fun resolveDeviceDspPlan_ignoresNonFiniteChannelBalanceAndNullRules() {
        assertNull(DeviceDspRuleResolver.resolve(null, profiles, "builtin_flat"))

        val nanRule = DeviceDspRule(
            deviceKey = "bt:headset",
            channelBalanceOverride = Float.NaN
        )
        assertNull(DeviceDspRuleResolver.resolve(nanRule, profiles, "builtin_flat"))
    }
}
