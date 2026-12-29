package com.filmex.app

import org.junit.Assert.*
import org.junit.Test

class WatchPointTest {
    @Test fun onlyRestoreValidIncompletePlayback() {
        val item = WatchPoint(42, "A", "", duration = 100000)
        assertFalse(item.resumable)
        assertTrue(item.copy(position = 94999).resumable)
        assertTrue(item.copy(position = 95000).completed)
        assertFalse(item.copy(position = 95000).resumable)
        assertFalse(item.copy(position = 1200, duration = -1).resumable)
        assertNotEquals(item.key, item.copy(season = 1, episode = 1).key)
    }
}
