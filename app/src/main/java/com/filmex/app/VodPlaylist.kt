package com.filmex.app

import okhttp3.HttpUrl

/** Only complete, clear transport-stream playlists. Never carry remote tags into an offline manifest. */
internal data class VodSegment(val url: HttpUrl, val seconds: Double)

internal fun parseVod(base: HttpUrl, text: String): List<VodSegment> {
    val lines = text.trim().lines().map { it.trim() }
    require(lines.first() == "#EXTM3U" && lines.last() == "#EXT-X-ENDLIST")
    val parts = mutableListOf<VodSegment>()
    var duration: Double? = null
    for (line in lines) {
        when {
            line.startsWith("#EXTINF:") -> {
                require(duration == null)
                duration = line.substringAfter(':').substringBefore(',').toDouble()
                require(duration.isFinite() && duration > 0)
            }
            line.startsWith("#EXT-X-KEY") || line.startsWith("#EXT-X-SESSION-KEY") ||
                line.startsWith("#EXT-X-STREAM-INF") || line.startsWith("#EXT-X-BYTERANGE") ||
                line.startsWith("#EXT-X-MAP") || line.startsWith("#EXT-X-GAP") ||
                line == "#EXT-X-DISCONTINUITY" -> error("unsupported playlist")
            line.isNotBlank() && !line.startsWith("#") -> {
                val resolved = requireNotNull(base.resolve(line))
                // An upgraded VOD manifest can still contain absolute HTTP segment URLs.
                // Match the upgraded origin before any network request.
                val url = if (base.isHttps) resolved.upgradeMediaScheme() else resolved
                require(url.scheme == base.scheme && url.host == base.host && url.port == base.port &&
                    url.username.isEmpty() && url.password.isEmpty())
                parts.add(VodSegment(url, requireNotNull(duration)))
                require(parts.size <= 12000)
                duration = null
            }
        }
    }
    require(parts.isNotEmpty() && duration == null)
    return parts
}
