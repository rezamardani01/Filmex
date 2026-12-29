package com.filmex.app

internal fun seekPosition(x: Float, width: Int, inset: Float, duration: Long): Long {
    if (duration <= 0 || width <= 2 * inset) return 0
    return (((x - inset) / (width - 2 * inset)).coerceIn(0f, 1f) * duration.toDouble()).toLong()
}

internal fun validRange(offset: Long, length: Long, range: String?, savedTag: String?, tag: String?): Boolean {
    if (offset <= 0 || length <= 0 || offset > Long.MAX_VALUE - length) return false
    val total = offset + length
    return !savedTag.isNullOrBlank() && tag == savedTag && range == "bytes $offset-${total - 1}/$total"
}

internal fun catalogMatch(id: Int, type: String, title: String, genre: Int, genres: List<com.filmex.app.data.model.Genre>) =
    id > 0 && type in setOf("movie", "serie") && title.isNotBlank() && title != "null" &&
        (genre == 0 || genres.any { it.id == genre })
