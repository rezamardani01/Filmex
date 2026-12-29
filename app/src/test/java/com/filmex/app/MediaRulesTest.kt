package com.filmex.app

import org.junit.Assert.*
import org.junit.Test
import com.filmex.app.data.model.Genre

class MediaRulesTest {
    @Test fun seekUsesPhysicalLeftAndRightEdges() {
        for (width in listOf(360, 800, 1920)) {
            assertEquals(0L, seekPosition(0f, width, 8f, 90000))
            assertEquals(45000L, seekPosition(width / 2f, width, 8f, 90000))
            assertEquals(90000L, seekPosition(width.toFloat(), width, 8f, 90000))
        }
    }
    @Test fun onlyAppendTheSameFileAndExactTail() {
        assertTrue(validRange(20, 80, "bytes 20-99/100", "v1", "v1"))
        assertFalse(validRange(20, 80, "bytes 20-99/100", "v1", "v2"))
        assertFalse(validRange(20, 80, "bytes 0-79/100", "v1", "v1"))
        assertFalse(validRange(20, 80, "bytes 20-99/100", null, null))
    }
    @Test fun rejectWrongTypesAndUnrelatedGenres() {
        val genres = listOf(Genre(7, "A"))
        assertTrue(catalogMatch(1, "movie", "A", 7, genres))
        assertFalse(catalogMatch(1, "movie", "A", 8, genres))
        assertFalse(catalogMatch(1, "other", "A", 7, genres))
        assertFalse(catalogMatch(0, "serie", "A", 0, genres))
    }
}
