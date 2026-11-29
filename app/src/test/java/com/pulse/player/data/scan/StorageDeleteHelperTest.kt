package com.pulse.player.data.scan

import android.content.ContextWrapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StorageDeleteHelperTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val dummyContext = ContextWrapper(null)

    @Test
    fun emptyTargetsReturnsEmptyReadyPlan() {
        val plan = StorageDeleteHelper.deleteOrPrepare(dummyContext, emptyList())
        assertTrue(plan is StorageDeletePlan.Ready)
        val ready = plan as StorageDeletePlan.Ready
        assertTrue(ready.deletedIds.isEmpty())
        assertTrue(ready.failedIds.isEmpty())
    }

    @Test
    fun deletesCopiedFileAndRemovesFromDisk() {
        val file = tempFolder.newFile("copied_song.mp3").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        assertTrue(file.exists())

        val target = StorageDeleteTarget(
            trackId = "copied_1",
            uri = file.toURI().toString(),
            dataPath = file.absolutePath,
            sourceType = "COPIED"
        )

        val plan = StorageDeleteHelper.deleteOrPrepare(dummyContext, listOf(target)) as StorageDeletePlan.Ready
        assertEquals(listOf("copied_1"), plan.deletedIds)
        assertTrue(plan.failedIds.isEmpty())
        assertFalse(file.exists())
    }

    @Test
    fun deletesFileUriTargetWithoutDataPathAndHandlesMissingFile() {
        val existing = tempFolder.newFile("local_song.flac").apply { writeBytes(byteArrayOf(9, 8, 7)) }
        val missing = File(tempFolder.root, "already_gone.mp3")

        val targets = listOf(
            StorageDeleteTarget(
                trackId = "file_1",
                uri = existing.toURI().toString(),
                dataPath = "",
                sourceType = "FILE"
            ),
            StorageDeleteTarget(
                trackId = "missing_1",
                uri = missing.toURI().toString(),
                dataPath = missing.absolutePath,
                sourceType = "COPIED"
            )
        )

        val plan = StorageDeleteHelper.deleteOrPrepare(dummyContext, targets) as StorageDeletePlan.Ready
        assertEquals(listOf("file_1", "missing_1"), plan.deletedIds)
        assertTrue(plan.failedIds.isEmpty())
        assertFalse(existing.exists())
    }
}
