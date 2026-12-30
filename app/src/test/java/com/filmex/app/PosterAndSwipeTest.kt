package com.filmex.app

import com.filmex.app.utils.localizedTitle
import com.filmex.app.data.model.Genre
import com.filmex.app.screens.genreTitles
import org.junit.Assert.assertEquals
import org.junit.Test

class PosterAndSwipeTest {
    @Test fun readsOnlyNamedMetadata() {
        assertEquals("سفر", localizedTitle("Trip", "<b>نام فیلم:</b> سفر<br>ژانر: اکشن"))
        assertEquals("شهر", localizedTitle("City", "نام سریال : شهر | سال: ۲۰۲۴"))
        assertEquals("City", localizedTitle("City", "خلاصه داستان: در شهر اتفاقی افتاد."))
    }

    @Test fun posterCaptionsExcludeQualityAndEditorialShelves() {
        val tags = listOf("تازه های باحال", "سریال های بروز شده", "انیمیشن", "480 زیرنویس",
            "انیمیشن", "اکشن", "درام").mapIndexed { i, label -> Genre(i + 1, label) }
        assertEquals(listOf("انیمیشن", "اکشن"), genreTitles(tags))
        assertEquals(listOf("انیمیشن"), genreTitles(tags, 1))
        assertEquals(emptyList<String>(), genreTitles(tags.take(2)))
    }

    @Test fun horizontalMovementRespectsTimeline() {
        assertEquals(90000L, swipePosition(30000L, 300000L, .5f))
        assertEquals(0L, swipePosition(30000L, 300000L, -.5f))
        assertEquals(15000L, swipePosition(10000L, 15000L, .8f))
    }
}
