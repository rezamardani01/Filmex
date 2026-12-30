package com.filmex.app.screens

import com.filmex.app.data.model.*
import org.junit.Assert.*
import org.junit.Test

class CatalogTest {
    private fun title(id: Int, year: Int) = Movie(id, "movie", "Title $id", "", year, 0.0, 0.0,
        null, "", "", emptyList(), emptyList(), emptyList())

    @Test fun recentAndStablePerSession() {
        val input = (1..18).map { title(it, 2025) } + title(19, 1989) + title(20, 2030)
        val first = spotlight(input + input, 2026, 10)
        assertEquals(6, first.distinct().size)
        assertTrue(first.all { it.year == 2025 })
        assertEquals(first, spotlight(input, 2026, 10))
        assertNotEquals(first, spotlight(input, 2026, 11))
        val next = spotlight(input, 2026, 11, first.map { it.id }.toSet())
        assertTrue(next.none { it in first })
    }

    @Test fun genreGridUsesUniqueIdsAndScenes() {
        val data = listOf(Genre(1,"اکشن"), Genre(2,"ترسناک"), Genre(3,"وحشت"),
            Genre(1,"انیمه"), Genre(4,"سال ۲۰۲۴"), Genre(0,"درام"))
        assertEquals(listOf(1,2), mainGenres(data).map { it.id })
    }

    @Test fun providerCanIntroduceNewGenresWithoutArt() {
        val rows = listOf(Genre(41, "  نوآر "), Genre(11, "نوآر"), Genre(3, "اسکار 2024"),
            Genre(4, " "), Genre(5, "دوبله"), Genre(6, "دانلود"), Genre(7, "کره ای"))
        assertEquals(listOf(Genre(41, "نوآر")), mainGenres(rows))
    }
}
