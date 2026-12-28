package com.filmex.app

import com.filmex.app.utils.LanguageUtils
import org.junit.Assert.*
import org.junit.Test

class LanguageUtilsTest {
    @Test fun retainPersianAndMixedTitles() {
        assertTrue(LanguageUtils.shouldDisplayTitle("درباره الی"))
        assertTrue(LanguageUtils.shouldDisplayTitle("فیلم 2024 • Film"))
        assertFalse(LanguageUtils.shouldDisplayTitle("  "))
    }

    @Test fun convertDigitsWithoutChangingNames() {
        assertEquals("Film ۲۰۲۴", LanguageUtils.digits("Film 2024"))
    }

    @Test fun historyKeepsLatestSpellingAndLimitsEntries() {
        val recent = LanguageUtils.recentQueries(listOf("film") + (1..9).map { it.toString() }, " Film ")
        assertEquals(8, recent.size)
        assertEquals("Film", recent.first())
        assertFalse("film" in recent)
        assertEquals(recent, LanguageUtils.recentQueries(recent, " "))
        assertEquals("دو کلمه", LanguageUtils.recentQueries(recent, "دو\nکلمه").first())
    }
}
