package com.filmex.app

import com.filmex.app.utils.synopsisText
import org.junit.Assert.assertEquals
import org.junit.Test

class SynopsisTextTest {
    @Test fun sourceBadgesAreNotPartOfTheStory() {
        assertEquals("سفر آغاز شد.", synopsisText("سفر آغاز شد.زیرنویس چسبیده پارسی", "X"))
        assertEquals("سفر آغاز شد.", synopsisText("سفر آغاز شد.\u200fزیر‌نویس\u00a0چسبیده فارسی\u200f", "X"))
        assertEquals("سفر آغاز شد.", synopsisText("خلاصه داستان: سفر آغاز شد. زیرنویس چسبیده فارسی", "X"))
        assertEquals("سفر آغاز شد.", synopsisText("نام اصلی سریال: X\nسفر آغاز شد.\nدوبله فارسی", "X"))
        assertEquals("او با زبان اصلی آشنا شد.", synopsisText("او با زبان اصلی آشنا شد.", "X"))
    }
    @Test fun labeledStory() {
        assertEquals("سفر آغاز شد.", synopsisText("نام اصلی: X<br>ژانر: اکشن<br>خلاصه داستان: سفر آغاز شد. بازیگران: الف", "X"))
        assertEquals("سفر آغاز شد.", synopsisText("نام سریال : X\nژانر: اکشن\nسفر آغاز شد.", "X"))
    }
    @Test fun metadataOnlyAndPlainStory() {
        assertEquals("", synopsisText("نام اصلی: X\nژانر: کمدی", "X"))
        assertEquals("یک شب در تهران.", synopsisText("یک شب در تهران.", "X"))
    }
}
