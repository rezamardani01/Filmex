package com.filmex.app

import com.filmex.app.utils.synopsisText
import org.junit.Assert.assertEquals
import org.junit.Test

class SynopsisTextTest {
    @Test fun labeledStory() {
        assertEquals("سفر آغاز شد.", synopsisText("نام اصلی: X<br>ژانر: اکشن<br>خلاصه داستان: سفر آغاز شد. بازیگران: الف", "X"))
        assertEquals("سفر آغاز شد.", synopsisText("نام سریال : X\nژانر: اکشن\nسفر آغاز شد.", "X"))
    }
    @Test fun metadataOnlyAndPlainStory() {
        assertEquals("", synopsisText("نام اصلی: X\nژانر: کمدی", "X"))
        assertEquals("یک شب در تهران.", synopsisText("یک شب در تهران.", "X"))
    }
}
