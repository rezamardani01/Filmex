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

    @Test fun durationAndResolutionNeedExplicitEvidence() {
        val feature = first.copy(duration = "۱۰۱ دقیقه", sources = listOf(
            Source(2, "دوبله فارسی 1080p", "", ""), Source(3, "4K زیرنویس", "", "")
        ))
        val choice = Refinement(minMinutes = 90, maxMinutes = 119, height = 2160,
            countryId = 1, audio = "دوبله فارسی")
        assertEquals(listOf(feature), choice.filter(input + feature))
        assertEquals(101, feature.copy(duration = "01:41:59").runtimeMinutes())
        assertNull(second.copy(duration = "1 فصل").runtimeMinutes())
        assertNull(first.copy(duration = "480p").runtimeMinutes())
        assertFalse("زیرنویس فارسی" in feature.audioLabels())
        assertEquals(listOf(1080, 2160), feature.heights().toList())
        assertTrue(choice.copy(maxMinutes = 100).filter(listOf(feature)).isEmpty())
    }

    @Test fun unknownDataAlwaysLastAndExcludedByRange() {
        val a = first.copy(title = "باران", facts = ExtraFacts(originalTitle = "Rain"))
        val b = second.copy(title = "ابر", facts = ExtraFacts(originalTitle = "Cloud"))
        val missing = first.copy(id = 3, title = "?", year = 0, imdb = 0.0)
        val rows = listOf(missing, a, b)
        assertEquals(listOf(b, a, missing), Refinement(order = Order.PERSIAN).filter(rows))
        assertEquals(listOf(a, b, missing), Refinement(order = Order.ENGLISH_DESC).filter(rows))
        assertEquals(listOf(a), Refinement(maxScore = 7.5f).filter(rows))
        assertEquals(listOf(b), Refinement(firstYear = 2021, lastYear = 2021).filter(rows))
    }

    @Test fun multiGenrePlaceholdersAreExcludedWithoutBlockingIncompleteFilmsOrSeries() {
        val placeholder = first.copy(imdb = 10.0, genres = first.genres + Genre(2, "اکشن"))
        assertFalse(placeholder.isCatalogTitle())
        assertFalse(placeholder.copy(title = "Other", id = 80, sources = emptyList()).isCatalogTitle())
        assertTrue(placeholder.copy(type = "serie").isCatalogTitle())
        assertTrue(placeholder.copy(imdb = 7.6).isCatalogTitle())
        assertTrue(placeholder.copy(duration = "90 min").isCatalogTitle())
        assertTrue(placeholder.copy(facts = ExtraFacts(originalTitle = "Original")).isCatalogTitle())
        assertTrue(placeholder.copy(sources = listOf(Source(1, "", "", "https://example.org/play"))).isCatalogTitle())
        assertTrue(placeholder.copy(trailer = "https://example.org/trailer").isCatalogTitle())
    }

    @Test fun onlyServerChangesRequirePageReset() {
        val q = ArchiveQuery(genreId = 1)
        assertTrue(q.samePageSet(q.copy(filters = Refinement(firstYear = 2000))))
        assertFalse(q.samePageSet(q.copy(genreId = 2)))
        assertFalse(q.samePageSet(q.copy(server = FilterType.BY_YEAR)))
        assertFalse(q.samePageSet(q.copy(filters = Refinement(countryId = 2))))
    }
}
