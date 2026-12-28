package com.filmex.app.data.repository

import org.json.JSONObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal fun JSONObject.videoPreview(): String? =
    sequenceOf("trailer", "trailer_url", "preview_url").mapNotNull { optString(it).toHttpUrlOrNull() }
        .firstOrNull { it.isHttps && it.username.isEmpty() && it.password.isEmpty() &&
            it.encodedPath.substringAfterLast('.').lowercase() in setOf("mp4", "webm", "m3u8", "mpd") }
        ?.toString()
