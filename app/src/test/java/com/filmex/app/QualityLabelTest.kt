package com.filmex.app

import com.filmex.app.data.model.Source
import com.filmex.app.data.model.qualityLabelOf
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class QualityLabelTest {
    @Test fun preferTheQualityInTheDownloadRow() {
        assertEquals("480 زیرنویس", qualityLabelOf("00MB لینک دانلود 480 زیرنویس 720p"))
        assertEquals("480 زیرنویس", qualityLabelOf("720p | ۸۰۰ MB لینک دانلود ۴۸۰ زیرنویس"))
        assertEquals("720 دوبله فارسی", qualityLabelOf("لینک دانلود مستقیم: ٧٢٠ دوبله فارسی | 1080p (1.4 GB)"))
        assertEquals("1080p زیرنویس", qualityLabelOf("1080p زیرنویس 1080p"))
    }

    @Test fun keepRealDetails() {
        for (label in listOf("1080p WEB-DL x265", "4K HDR", "720p دوبله فارسی", "HD", "480 زیرنویس", "4K 2160p")) {
            assertEquals(label, qualityLabelOf(label))
        }
        assertEquals("کیفیت نامشخص", qualityLabelOf("480MB لینک دانلود"))
    }

    @Test fun oldCacheAndNewEntriesHaveTheSameDisplayAndSource() {
        val original = Source(8, "00MB لینک دانلود 480 زیرنویس 720p", "mp4", "https://example.org/720p.mp4")
        val json = Json.encodeToString(original)
        assertFalse(json.contains("qualityLabel"))
        val restored = Json.decodeFromString<Source>(json)
        assertEquals(original, restored)
        assertEquals("480 زیرنویس", restored.qualityLabel)
        assertEquals("720p", original.copy(quality = "720p").qualityLabel)
    }
}
