package com.filmex.app

import com.filmex.app.screens.uniquePreviews
import org.junit.Assert.assertEquals
import org.junit.Test

class UniquePreviewsTest {
    @Test fun respectsDisplayOrderAndKeepsFullCatalog() {
        val rows = linkedMapOf("crime" to listOf(1, 2, 3, 4, 5), "new" to listOf(1, 2, 3, 4))
        val previews = uniquePreviews(listOf("new", "crime"), rows, listOf(1), limit = 2)
        assertEquals(setOf(2, 3), previews["new"])
        assertEquals(setOf(4, 5), previews["crime"])
        assertEquals(5, rows.getValue("crime").size)
    }

    @Test fun distinguishesMoviesAndSeries() {
        val rows = mapOf(1 to listOf("movie" to 7, "serie" to 7))
        assertEquals(setOf("serie" to 7), uniquePreviews(listOf(1), rows, listOf("movie" to 7))[1])
    }
}
