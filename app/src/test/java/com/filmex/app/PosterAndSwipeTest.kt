package com.filmex.app

import com.filmex.app.utils.localizedTitle
import org.junit.Assert.assertEquals
import org.junit.Test

class PosterAndSwipeTest {
    @Test fun readsOnlyNamedMetadata() {
        assertEquals("سفر", localizedTitle("Trip", "<b>نام فیلم:</b> سفر<br>ژانر: اکشن"))
        assertEquals("شهر", localizedTitle("City", "نام سریال : شهر | سال: ۲۰۲۴"))
        assertEquals("City", localizedTitle("City", "خلاصه داستان: در شهر اتفاقی افتاد."))
    }

    @Test fun horizontalMovementRespectsTimeline() {
        assertEquals(90000L, swipePosition(30000L, 300000L, .5f))
        assertEquals(0L, swipePosition(30000L, 300000L, -.5f))
        assertEquals(15000L, swipePosition(10000L, 15000L, .8f))
    }
}
