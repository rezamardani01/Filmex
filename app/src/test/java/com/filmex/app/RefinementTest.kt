package com.filmex.app

import com.filmex.app.data.model.*
import org.junit.Assert.*
import org.junit.Test

class RefinementTest {
    private val first = Movie(1, "movie", "A", "", 2003, 7.5, 0.0, null, "", "",
        listOf(Genre(1, "درام")), listOf(Source(1, "HD", "", "")), listOf(Country(1, "ایران", "")))
    private val second = first.copy(id = 2, year = 2021, imdb = 8.5, title = "B", type = "serie")
    private val input = listOf(second, first)

    @Test fun combineInclusiveBoundsAndMetadata() {
        val filter = Refinement("movie", setOf("درام"), "ایران", "HD", 2003, 2003, 7.5f, 8f)
        assertEquals(listOf(first), filter.filter(input))
        assertTrue(filter.copy(quality = "SD").filter(input).isEmpty())
        assertTrue(filter.copy(genres = setOf("درام", "اکشن")).filter(input).isEmpty())
    }

    @Test fun stableOrderingAndMissingScores() {
        assertEquals(input, Refinement().filter(input))
        assertEquals(input.reversed(), Refinement(order = Order.AZ).filter(input))
        val unknown = first.copy(imdb = 0.0)
        assertEquals(unknown, Refinement(order = Order.LOWEST).filter(input + unknown).last())
    }
}
