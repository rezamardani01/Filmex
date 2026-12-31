package com.filmex.app.data.repository

import org.json.JSONObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal fun JSONObject.isPreviewSource(): Boolean {
    val label = listOf("quality", "type", "title", "label").joinToString(" ") { optString(it) }
        .lowercase().replace('ي','ی')
    return listOf("تیزر", "تریلر", "پیش نمایش", "پیش‌نمایش", "trailer", "teaser", "preview").any { it in label } ||
        optBoolean("is_trailer", false)
}

internal fun JSONObject.videoPreview(trailerRow: Boolean = false): String? {
    val sources = optJSONArray("sources")
    val clips = (0 until (sources?.length() ?: 0)).asSequence()
        .mapNotNull { sources?.optJSONObject(it) }.filter { trailerRow || it.isPreviewSource() }.map { it.optString("url") }
    val urls = sequenceOf("trailer", "trailer_url", "preview_url", "teaser", "trailerUrl", "teaser_url", "preview", "teaserUrl", "previewUrl")
        .map { optJSONObject(it)?.optString("url") ?: optString(it) } + clips
    return urls.mapNotNull { it.trim().toHttpUrlOrNull() }
        .firstOrNull { it.username.isEmpty() && it.password.isEmpty() &&
            it.host !in setOf("www.youtube.com","youtube.com","youtu.be","www.aparat.com") &&
            it.encodedPath.substringAfterLast('.').lowercase() !in setOf("html","jpg","png","webp") }
        ?.toString()
}

internal fun JSONObject.extraFacts(): com.filmex.app.data.model.ExtraFacts {
    fun field(key: String) = (opt(key) as? String)?.trim()?.takeIf {
        it.length in 1..60 && it.lowercase() !in listOf("unknown", "null", "n/a") && !it.contains("://")
    }
    return com.filmex.app.data.model.ExtraFacts(field("language"),
        opt("dubbed") as? Boolean, opt("has_subtitles") as? Boolean,
        field("age_rating"), field("release_status"))
}
