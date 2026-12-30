package com.filmex.app.data.model

private val whitespace = Regex("\\s+")
internal fun normalizedTag(raw: String) = raw.trim().replace('ي','ی').replace('ك','ک')
    .replace('‌',' ').replace(whitespace," ")
