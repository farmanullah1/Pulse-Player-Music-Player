package com.pulse.player.data.errorlog

import com.pulse.player.data.AppError
import com.pulse.player.data.CrashLogStore
import com.pulse.player.data.ErrorCategory
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ErrorLogStoreAndExporterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Before
    fun setUp() {
        BreadcrumbRecorder.clear()
        ErrorLogStore.installDir(tempFolder.newFolder("error_store"))
        ErrorLogStore.clearAll()
    }

    @After
    fun tearDown() {
        ErrorLogStore.clearAll()
        BreadcrumbRecorder.clear()
    }

    @Test
    fun deduplication_incrementsCountAndUpdatesStatusLifecycle() {
        BreadcrumbRecorder.recordScreen("Home")
        BreadcrumbRecorder.record("Started library scan")

        val first = ErrorLogStore.recordAppError(
            AppError(
                timestampMs = 1_000L,
                category = ErrorCategory.SCAN,
                title = "Folder Scan Failed",
                message = "Unable to open /storage/emulated/0/Music/Private",
                technicalDetails = "at com.pulse.player.data.scan.SafScanner.scan(SafScanner.kt:44)"
            )
        )
        assertEquals(ErrorStatus.NEW, first.status)
        assertEquals(1, first.occurrenceCount)
        assertFalse(first.message.contains("Private"))
        assertTrue(first.autoSteps.any { it.contains("Started library scan") })

        ErrorLogStore.updateStatus(first.id, ErrorStatus.RESOLVED)
        assertEquals(ErrorStatus.RESOLVED, ErrorLogStore.entries.value.first().status)

        // Same signature occurs again -> automatically transitions RESOLVED -> RECURRING
        val second = ErrorLogStore.recordAppError(
            AppError(
                timestampMs = 2_000L,
                category = ErrorCategory.SCAN,
                title = "Folder Scan Failed",
                message = "Unable to open /storage/emulated/0/Music/Other",
                technicalDetails = "at com.pulse.player.data.scan.SafScanner.scan(SafScanner.kt:44)"
            )
        )
        assertEquals(ErrorStatus.RECURRING, second.status)
        assertEquals(2, second.occurrenceCount)
        assertEquals(1_000L, second.firstSeenMs)
        assertEquals(2_000L, second.lastSeenMs)
        assertEquals(1, ErrorLogStore.entries.value.size)
    }

    @Test
    fun ignoredNonFatalStaysIgnored_fatalReopensToRecurring() {
        val err = ErrorLogStore.recordAppError(
            AppError(
                timestampMs = 1_000L,
                category = ErrorCategory.AUDIO_FX,
                title = "Equalizer Warning",
                message = "Standby mode active"
            )
        )
        ErrorLogStore.updateStatus(err.id, ErrorStatus.IGNORED)

        val repeatErr = ErrorLogStore.recordAppError(
            AppError(
                timestampMs = 2_000L,
                category = ErrorCategory.AUDIO_FX,
                title = "Equalizer Warning",
                message = "Standby mode active"
            )
        )
        assertEquals(ErrorStatus.IGNORED, repeatErr.status)

        val crash = CrashLogStore.buildCrashRecord(
            exceptionClass = "java.lang.IllegalStateException",
            message = "Boom",
            threadName = "main",
            stackTrace = "at com.pulse.player.MainActivity.onCreate(MainActivity.kt:50)",
            nowMs = 3_000L
        )
        val c1 = ErrorLogStore.recordFatalCrash(crash)
        ErrorLogStore.updateStatus(c1.id, ErrorStatus.IGNORED)
        val c2 = ErrorLogStore.recordFatalCrash(crash.copy(lastSeenMs = 4_000L))
        assertEquals(ErrorStatus.RECURRING, c2.status)
    }

    @Test
    fun notesAndClearClosedPersistAcrossReload() {
        val dir = tempFolder.newFolder("reload_store")
        ErrorLogStore.installDir(dir)

        val e1 = ErrorLogStore.recordAppError(
            AppError(category = ErrorCategory.PLAYBACK, title = "Error One", message = "First failure")
        )
        val e2 = ErrorLogStore.recordAppError(
            AppError(category = ErrorCategory.BACKUP, title = "Error Two", message = "Second failure")
        )
        ErrorLogStore.updateStatus(e1.id, ErrorStatus.RESOLVED)
        ErrorLogStore.updateUserNotes(e2.id, "Repro with test@email.com path /storage/emulated/0/Music/Song.mp3")

        // Reload from disk
        ErrorLogStore.installDir(dir)
        val reloaded = ErrorLogStore.entries.value
        assertEquals(2, reloaded.size)
        val reloadedE2 = reloaded.first { it.id == e2.id }
        assertFalse(reloadedE2.userNotes.contains("test@email.com"))
        assertFalse(reloadedE2.userNotes.contains("Song.mp3"))

        ErrorLogStore.clearClosed()
        assertEquals(1, ErrorLogStore.entries.value.size)
        assertEquals(e2.id, ErrorLogStore.entries.value.first().id)
    }

    @Test
    fun exporter_formatsValidJsonAndReadableTxtWithStrictRedaction() {
        BreadcrumbRecorder.record("Opened Equalizer")
        val e = ErrorLogStore.recordAppError(
            AppError(
                category = ErrorCategory.PLAYBACK,
                title = "Playback Error",
                message = "Failed for user@example.com",
                technicalDetails = "at com.pulse.player.playback.PlayerController.play(PlayerController.kt:120)"
            )
        )
        ErrorLogStore.updateUserNotes(e.id, "Private user note")
        val current = ErrorLogStore.entries.value

        val jsonStr = LogExporter.formatAsJson(current, strictRedaction = true)
        val json = JSONObject(jsonStr)
        assertEquals(1, json.getInt("schemaVersion"))
        assertTrue(json.getBoolean("strictRedaction"))
        assertEquals(1, json.getInt("entryCount"))
        val item = json.getJSONArray("entries").getJSONObject(0)
        assertEquals("Android Device (Redacted)", item.getString("deviceModel"))
        assertEquals("", item.getString("userNotes"))

        val txtStr = LogExporter.formatAsText(current, strictRedaction = false)
        assertTrue(txtStr.contains("Pulse Music Player Error Log"))
        assertTrue(txtStr.contains("Steps to Reproduce:"))
        assertTrue(txtStr.contains("Private user note"))
        assertFalse(txtStr.contains("user@example.com"))
    }

    @Test
    fun breadcrumbRecorder_capsAtTwelveItems() {
        repeat(20) { i ->
            BreadcrumbRecorder.record("Step $i")
        }
        val snap = BreadcrumbRecorder.snapshot()
        assertEquals(12, snap.size)
        assertTrue(snap.last().endsWith("Step 19"))
        assertTrue(snap.first().endsWith("Step 8"))
    }
}
