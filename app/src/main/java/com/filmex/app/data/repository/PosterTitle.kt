package com.filmex.app.data.repository

import com.filmex.app.utils.localizedTitle
import org.json.JSONObject

internal fun JSONObject.posterTitle(): String {
    for (key in listOf("title_fa", "fa_title", "persian_title", "titleFa", "title_persian")) {
        val value = optString(key, "").trim()
        if (value.any { it in 'آ'..'غ' || it in 'ف'..'ي' || it in "پچژگکی" }) return value
    }
    return localizedTitle(optString("title", ""), optString("description", ""))
}
