package com.filmex.app.data.model

enum class Order { ORIGINAL, NEWEST, OLDEST, HIGHEST, LOWEST, AZ, ZA }

data class Refinement(
    val kind: String = "",
    val genres: Set<String> = emptySet(),
    val country: String = "",
    val quality: String = "",
    val firstYear: Int = 0,
    val lastYear: Int = 0,
    val minScore: Float = 0f,
    val maxScore: Float = 10f,
    val order: Order = Order.ORIGINAL
) : java.io.Serializable {
    fun filter(input: List<Movie>): List<Movie> {
        val matches = input.filter { m ->
            (kind.isEmpty() || kind == m.type) &&
                (country.isEmpty() || m.country.any { it.title == country }) &&
                (quality.isEmpty() || m.sources.any { it.quality == quality }) &&
                genres.all { name -> m.genres.any { it.title == name } } &&
                (firstYear == 0 || m.year >= firstYear) &&
                (lastYear == 0 || m.year in 1..lastYear) &&
                ((minScore == 0f && maxScore == 10f) ||
                    (m.imdb > 0 && m.imdb >= minScore && m.imdb <= maxScore))
        }
        return when (order) {
            Order.ORIGINAL -> matches
            Order.NEWEST -> matches.sortedByDescending { it.year }
            Order.OLDEST -> matches.sortedBy { if (it.year > 0) it.year else Int.MAX_VALUE }
            Order.HIGHEST -> matches.sortedByDescending { it.imdb }
            Order.LOWEST -> matches.sortedBy { if (it.imdb > 0) it.imdb else Double.MAX_VALUE }
            Order.AZ -> matches.sortedBy { it.title.lowercase() }
            Order.ZA -> matches.sortedByDescending { it.title.lowercase() }
        }
    }
}
