package com.filmex.app

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.*
import org.junit.Test

class VodPlaylistTest {
    private val base = "https://example.invalid/test/film.m3u8".toHttpUrl()
    private val data = "#EXTM3U\n#EXTINF:5,\nclip.ts\n#EXT-X-ENDLIST"
    @Test fun resolveOnlyClearFiniteSegments() {
        assertEquals("/test/clip.ts", parseVod(base, data).single().url.encodedPath)
        for (invalid in listOf(data.substringBefore("#EXT-X-ENDLIST"),
            data.replace("clip.ts","https://other.invalid/file.ts"),
            data.replace("#EXTINF", "#EXT-X-KEY:METHOD=AES-128\n#EXTINF"),
            data.replace("#EXTINF", "#EXT-X-BYTERANGE:2000\n#EXTINF"))) {
            assertTrue(runCatching { parseVod(base,invalid) }.isFailure)
        }
    }
}
