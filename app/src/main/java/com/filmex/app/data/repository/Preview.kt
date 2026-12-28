package com.filmex.app.data.repository

import org.json.JSONObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal fun JSONObject.videoPreview(): String? =
    sequenceOf("trailer", "trailer_url", "preview_url").mapNotNull { optString(it).toHttpUrlOrNull() }
        .firstOrNull { it.isHttps && it.username.isEmpty() && it.password.isEmpty() &&
            it.encodedPath.substringAfterLast('.').lowercase() in setOf("mp4", "webm", "m3u8", "mpd") }
        ?.toString()

internal fun JSONObject.extraFacts(): com.filmex.app.data.model.ExtraFacts {
    fun field(key: String) = (opt(key) as? String)?.trim()?.takeIf {
        it.length in 1..60 && it.lowercase() !in listOf("unknown", "null", "n/a") && !it.contains("://")
    }
    return com.filmex.app.data.model.ExtraFacts(field("language"),
        opt("dubbed") as? Boolean, opt("has_subtitles") as? Boolean,
        field("age_rating"), field("release_status"))
}
