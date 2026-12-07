package com.pulse.player.data.scan

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderExclusionTest {

    @Test
    fun `exact and subfolder paths match case-insensitively without sibling false positives`() {
        assertTrue(isFolderExcluded("/storage/emulated/0/Music", "/storage/emulated/0/Music"))
        assertTrue(isFolderExcluded("/storage/emulated/0/music/", "/storage/emulated/0/Music/"))
        assertTrue(isFolderExcluded("/storage/emulated/0/Music/Rock/Live", "/storage/emulated/0/Music"))

        assertFalse(isFolderExcluded("/storage/emulated/0/Music2", "/storage/emulated/0/Music"))
        assertFalse(isFolderExcluded("/storage/emulated/0/Music Videos", "/storage/emulated/0/Music"))
        assertFalse(isFolderExcluded("/storage/emulated/0/Music", ""))
        assertFalse(isFolderExcluded("/storage/emulated/0/Music", "/"))
    }
}
