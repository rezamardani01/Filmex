package com.filmex.app

import com.filmex.app.data.model.*
import com.filmex.app.utils.titlePair
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test

class CatalogNamesTest {
    @Test fun recognizesProviderHeadingsWithoutConsumingGenre() {
        val pair = titlePair("Alice", "نام اصلی سریال : Alice امتیاز سریال : ۷ نام پارسی سریال : آلیسژانر : درام")
        assertEquals("آلیس", pair.display)
        assertEquals("Alice", pair.english)
        assertEquals("سفر", titlePair("Trip", "<b>نام پارسی فیلم</b>： سفر<br>ژانر : اکشن").display)
        assertEquals("شهر", titlePair("City", "نام فارسی : شهر | سال: ۲۰۲۴").display)
    }

    @Test fun avoidsGuessingNamesFromPlot() {
        assertEquals("City", titlePair("City", "خلاصه داستان: نام فیلم: شهر").display)
        assertEquals("City", titlePair("City", "نام پارسی فیلم: نامشخص").display)
        assertEquals("Alice", titlePair("آلیس", "نام اصلی سریال : Aliceژانر: درام").english)
    }

    @Test fun preservesNamesAcrossSearchSeriesAndStorage() {
        val source = Poster(1, "آلیس", "serie", "", 2020, 7.0, 0.0, null, "", "",
            emptyList(), emptyList(), emptyList(), facts = ExtraFacts(originalTitle = "Alice"))
        val movie = source.toSeries().toMovie()
        assertEquals("آلیس", movie.title)
        assertEquals("Alice", Json.decodeFromString<Movie>(Json.encodeToString(movie)).facts.originalTitle)
        val fav = FavoriteItem(1, "serie", movie.title, "", 2020, 7.0, 0.0, null, "", "",
            emptyList(), emptyList(), facts = movie.facts)
        assertEquals(fav, Json.decodeFromString<FavoriteItem>(Json.encodeToString(fav)))
        assertNull(Json.decodeFromString<ExtraFacts>("{}").originalTitle)
    }
}
