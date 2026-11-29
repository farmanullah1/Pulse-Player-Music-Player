package com.pulse.player.data.db

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DaoPagingTest {

    @Test
    fun loadDaoPagesRetrievesAll850TracksAcross250RowChunks() = runTest {
        val dataset = (0 until 850).map { i -> "track_$i" }
        val recordedCalls = mutableListOf<Pair<Int, Int>>()

        val loaded = loadDaoPages(pageSize = DAO_PAGE_SIZE) { limit, offset ->
            recordedCalls += limit to offset
            if (offset >= dataset.size) emptyList()
            else dataset.subList(offset, minOf(offset + limit, dataset.size))
        }

        assertEquals(dataset, loaded)
        assertEquals(
            listOf(250 to 0, 250 to 250, 250 to 500, 250 to 750),
            recordedCalls
        )
    }

    @Test
    fun loadDaoPagesTerminatesOnExactPageMultiple() = runTest {
        val dataset = (0 until 500).map { i -> "row_$i" }
        val recordedCalls = mutableListOf<Pair<Int, Int>>()

        val loaded = loadDaoPages(pageSize = 250) { limit, offset ->
            recordedCalls += limit to offset
            if (offset >= dataset.size) emptyList()
            else dataset.subList(offset, minOf(offset + limit, dataset.size))
        }

        assertEquals(dataset, loaded)
        assertEquals(listOf(250 to 0, 250 to 250, 250 to 500), recordedCalls)
    }

    @Test
    fun loadDaoPagesHonorsMaxItemsAndEmptyInput() = runTest {
        val emptyLoaded = loadDaoPages<String>(pageSize = 250) { _, _ -> emptyList() }
        assertTrue(emptyLoaded.isEmpty())

        val dataset = (0 until 600).toList()
        val capped = loadDaoPages(pageSize = 250, maxItems = 300) { limit, offset ->
            dataset.subList(offset, minOf(offset + limit, dataset.size))
        }
        assertEquals((0 until 300).toList(), capped)
    }
}
