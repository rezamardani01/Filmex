package com.filmex.app.data.repository

import com.filmex.app.utils.titlePair
import org.json.JSONObject

private val localizedFields = listOf("title_fa", "fa_title", "persian_title", "titleFa", "title_persian")

internal fun JSONObject.posterNames() = titlePair(
    optString("title", ""),
    optString("description", ""),
    localizedFields.firstNotNullOfOrNull { key -> (opt(key) as? String)?.takeIf { it.isNotBlank() } }
)
