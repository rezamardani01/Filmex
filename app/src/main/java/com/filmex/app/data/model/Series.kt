package com.filmex.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Series(
    val id: Int,
    val type: String,
    val title: String,
    val description: String,
    val year: Int,
    val imdb: Double,
    val rating: Double,
    val duration: String?,
    val image: String,
    val cover: String,
    val genres: List<Genre>,
    val country: List<Country>,
    val trailer: String? = null,
    val facts: ExtraFacts = ExtraFacts()
) {
    // Convert Series to Movie for compatibility with existing UI components
    fun toMovie(): Movie {
        return Movie(
            id = id,
            type = type,
            title = title,
            description = description,
            year = year,
            imdb = imdb,
            rating = rating,
            duration = duration,
            image = image,
            cover = cover,
            genres = genres,
            sources = emptyList(), // Series don't have sources in this model
            country = country, trailer = trailer, facts = facts
        )
    }
}

@Serializable
data class Season(
    val id: Int,
    val title: String,
    val episodes: List<Episode>,
    val trailer: String? = null
)

@Serializable
data class Episode(
    val id: Int,
    val title: String,
    val description: String,
    val duration: String?,
    val image: String,
    val sources: List<Source>,
    val trailer: String? = null
)

@Serializable
data class WatchedEpisode(
    val seriesId: Int,
    val seasonId: Int,
    val episodeId: Int,
    val watchedAt: Long = System.currentTimeMillis()
)

internal fun Series.previewFor(seasons: List<Season>, selected: Int): String? {
    fun Season.clip() = trailer ?: episodes.firstNotNullOfOrNull { it.trailer }
    return trailer ?: seasons.getOrNull(selected)?.clip() ?: seasons.firstNotNullOfOrNull { it.clip() }
}
