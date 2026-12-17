package com.pulse.player.ui

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ComposeStabilityAuditTest {

    private fun resolveAppSrcDir(): File {
        val direct = File("src/main/java/com/pulse/player")
        if (direct.isDirectory) return direct
        val nested = File("app/src/main/java/com/pulse/player")
        if (nested.isDirectory) return nested
        error("Unable to locate app/src/main/java/com/pulse/player from ${File(".").absolutePath}")
    }

    @Test
    fun `every LazyList items and itemsIndexed call specifies an explicit key`() {
        val uiRoot = File(resolveAppSrcDir(), "ui")
        val missingKey = mutableListOf<String>()
        val callStartRegex = Regex("""\b(items|itemsIndexed)\s*\(""")

        uiRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val text = file.readText()
                var idx = 0
                while (true) {
                    val match = callStartRegex.find(text, idx) ?: break
                    val line = text.substring(0, match.range.first).count { it == '\n' } + 1
                    val openParenIdx = text.indexOf('(', match.range.first)
                    val argEndIdx = findMatchingParen(text, openParenIdx)
                    if (argEndIdx > openParenIdx) {
                        val argsBlock = text.substring(openParenIdx + 1, argEndIdx)
                        if (!Regex("""\bkey\s*=""").containsMatchIn(argsBlock)) {
                            missingKey += "${file.name}:$line (${match.value.trim()})"
                        }
                    }
                    idx = match.range.last + 1
                }
            }

        assertTrue(
            "Found LazyList items/itemsIndexed calls missing key = : $missingKey",
            missingKey.isEmpty()
        )
    }

    @Test
    fun `immutable UI state and list row models carry @Immutable annotation`() {
        val srcRoot = resolveAppSrcDir()
        val expectedAnnotatedModels = listOf(
            "playback/PlaybackModels.kt" to "data class Track(",
            "playback/PlaybackModels.kt" to "data class PlaybackUiState(",
            "data/settings/SettingsModelsAndKeys.kt" to "data class SoundProfile(",
            "data/settings/SettingsModelsAndKeys.kt" to "data class DeviceDspRule(",
            "ui/screens/DuplicatesComponents.kt" to "data class DupGroupWithMembers(",
            "ui/theme/Color.kt" to "data class Skin(",
            "ui/theme/Color.kt" to "data class PulseTokens(",
            "ui/themes/PlayerThemes.kt" to "data class PlayerTheme(",
            "data/errorlog/ErrorLogModels.kt" to "data class ErrorLogEntry(",
            "playback/ExternalHistoryParser.kt" to "data class HistoryImportPreview(",
            "data/backup/CompatRestore.kt" to "data class CompatRestorePreview(",
            "data/backup/CompatRestore.kt" to "data class CompatRestoreReport(",
            "ui/viewmodel/PlaybackFxCoordinator.kt" to "data class ResolvedDeviceDspPlan(",
            "library/SmartPlaylistEngine.kt" to "data class SmartRules(",
            "ui/viewmodel/MainUiModels.kt" to "data class RecycledTrackItem("
        )

        expectedAnnotatedModels.forEach { (relPath, signature) ->
            val file = File(srcRoot, relPath)
            val content = file.readText()
            val pos = content.indexOf(signature)
            assertTrue("Missing $signature in $relPath", pos >= 0)
            val prefixWindow = content.substring(maxOf(0, pos - 64), pos)
            assertTrue(
                "Expected @Immutable before $signature in $relPath",
                prefixWindow.contains("@Immutable")
            )
        }
    }

    private fun findMatchingParen(text: String, openParenIdx: Int): Int {
        var depth = 0
        var inString = false
        var escape = false
        for (i in openParenIdx until text.length) {
            val ch = text[i]
            if (escape) {
                escape = false
                continue
            }
            if (ch == '\\' && inString) {
                escape = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                when (ch) {
                    '(' -> depth++
                    ')' -> {
                        depth--
                        if (depth == 0) return i
                    }
                }
            }
        }
        return -1
    }
}
