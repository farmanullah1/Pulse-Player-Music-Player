package com.pulse.player.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LauncherShortcutIntentParserTest {

    @Test
    fun parseAction_mapsAllSupportedPulseShortcutAndTileActions() {
        assertEquals(
            LauncherShortcutAction.SHUFFLE_ALL,
            LauncherShortcutIntentParser.parseAction(LauncherShortcutIntentParser.ACTION_SHUFFLE_ALL)
        )
        assertEquals(
            LauncherShortcutAction.SHUFFLE_FAVORITES,
            LauncherShortcutIntentParser.parseAction(LauncherShortcutIntentParser.ACTION_SHUFFLE_FAVORITES)
        )
        assertEquals(
            LauncherShortcutAction.OPEN_SEARCH,
            LauncherShortcutIntentParser.parseAction(LauncherShortcutIntentParser.ACTION_OPEN_SEARCH)
        )
        assertEquals(
            LauncherShortcutAction.RESUME_QUEUE,
            LauncherShortcutIntentParser.parseAction(LauncherShortcutIntentParser.ACTION_RESUME_QUEUE)
        )
        assertEquals(
            LauncherShortcutAction.TILE_TOGGLE_PLAY,
            LauncherShortcutIntentParser.parseAction("  ${LauncherShortcutIntentParser.ACTION_TILE_TOGGLE_PLAY}  ")
        )
        assertEquals(
            LauncherShortcutAction.OPEN_SLEEP_TIMER,
            LauncherShortcutIntentParser.parseAction(LauncherShortcutIntentParser.ACTION_OPEN_SLEEP_TIMER)
        )
        assertEquals(
            LauncherShortcutAction.OPEN_EQUALIZER,
            LauncherShortcutIntentParser.parseAction(LauncherShortcutIntentParser.ACTION_OPEN_EQUALIZER)
        )
        assertEquals(
            LauncherShortcutAction.OPEN_TODAY,
            LauncherShortcutIntentParser.parseAction(LauncherShortcutIntentParser.ACTION_OPEN_TODAY)
        )
    }

    @Test
    fun parseAction_returnsNullForUnknownOrBlankIntents() {
        assertNull(LauncherShortcutIntentParser.parseAction(null))
        assertNull(LauncherShortcutIntentParser.parseAction(""))
        assertNull(LauncherShortcutIntentParser.parseAction("   "))
        assertNull(LauncherShortcutIntentParser.parseAction("android.intent.action.MAIN"))
        assertNull(LauncherShortcutIntentParser.parseAction("pulse.UNKNOWN"))
    }
}
