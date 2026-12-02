package com.pulse.player.data.errorlog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogSanitizerTest {

    @Test
    fun sanitizeText_scrubsTokensKeysEmailsIpsAndPaths() {
        val raw = """
            Failed syncing /storage/emulated/0/Music/My Private Band/track.flac
            from content://com.android.externalstorage.documents/tree/primary%3AMusic/doc
            with Bearer eyJhbGciOiJIUzI1NiJ9.secretPayloadToken123
            and AIzaSyDummyKey1234567890ABCDEF
            url=https://example.com/api?api_key=my_secret_val&user=alice@example.org
            host=192.168.1.42
            data=/data/user/0/com.pulse.player/files/private_notes.txt
        """.trimIndent()

        val clean = LogSanitizer.sanitizeText(raw)

        assertFalse(clean.contains("My Private Band"))
        assertFalse(clean.contains("track.flac"))
        assertFalse(clean.contains("secretPayloadToken123"))
        assertFalse(clean.contains("AIzaSyDummyKey1234567890ABCDEF"))
        assertFalse(clean.contains("my_secret_val"))
        assertFalse(clean.contains("alice@example.org"))
        assertFalse(clean.contains("192.168.1.42"))
        assertFalse(clean.contains("private_notes.txt"))

        assertTrue(clean.contains("[REDACTED_PATH]"))
        assertTrue(clean.contains("Bearer [REDACTED_TOKEN]"))
        assertTrue(clean.contains("[REDACTED_KEY]"))
        assertTrue(clean.contains("api_key=[REDACTED_SECRET]"))
        assertTrue(clean.contains("[REDACTED_EMAIL]"))
        assertTrue(clean.contains("[REDACTED_IP]"))
    }

    @Test
    fun sanitizeContext_redactsSensitiveKeysAndValues() {
        val ctx = mapOf(
            "Subsystem" to "BACKUP",
            "authToken" to "abc123456",
            "userEmail" to "listener@domain.com",
            "FolderHint" to "/storage/emulated/0/Music/Jazz"
        )
        val clean = LogSanitizer.sanitizeContext(ctx)

        assertEquals("BACKUP", clean["Subsystem"])
        assertEquals("[REDACTED]", clean["authToken"])
        assertEquals("[REDACTED]", clean["userEmail"])
        assertEquals("[REDACTED_PATH]", clean["FolderHint"])
    }

    @Test
    fun applyStrictRedaction_masksDeviceAndClearsNotes() {
        val entry = ErrorLogEntry(
            signature = "sig",
            firstSeenMs = 1000L,
            lastSeenMs = 1000L,
            deviceModel = "Google Pixel 9 Pro",
            osVersion = "Android 15 (API 35)",
            title = "Scan Warning",
            message = "Failed reading /storage/emulated/0/Music/Demo.mp3",
            userNotes = "Happened right after I renamed my personal folder",
            context = mapOf("Subsystem" to "SCAN", "DeviceSerial" to "XYZ123")
        )

        val redacted = LogSanitizer.applyStrictRedaction(entry)

        assertEquals("Android Device (Redacted)", redacted.deviceModel)
        assertEquals("", redacted.userNotes)
        assertFalse(redacted.message.contains("Demo.mp3"))
        assertFalse(redacted.context.containsKey("DeviceSerial"))
        assertEquals("SCAN", redacted.context["Subsystem"])
    }
}
