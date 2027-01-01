package com.filmex.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Movie(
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
    val sources: List<Source>,
    val country: List<Country>,
    val trailer: String? = null,
    val facts: ExtraFacts = ExtraFacts()
)

@Serializable
data class Genre(
    val id: Int,
    val title: String
)

@Serializable
data class Source(
    val id: Int,
    val quality: String,
    val type: String,
    val url: String
) {
    @kotlinx.serialization.Transient
    val qualityLabel: String = qualityLabelOf(quality)
}

@Serializable
data class Country(
    val id: Int,
    val title: String,
    val image: String
)
@Serializable
data class ExtraFacts(
    val language: String? = null,
    val dubbed: Boolean? = null,
    val subtitles: Boolean? = null,
    val age: String? = null,
    val release: String? = null,
    val originalTitle: String? = null
)
