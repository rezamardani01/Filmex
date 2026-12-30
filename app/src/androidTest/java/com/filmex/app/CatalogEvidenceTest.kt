package com.filmex.app

import androidx.test.platform.app.InstrumentationRegistry
import com.filmex.app.data.model.*
import com.filmex.app.data.repository.*
import kotlinx.coroutines.runBlocking
import org.junit.Test

class CatalogEvidenceTest {
    @Test fun sampleThroughAppRepositories() {
        if (InstrumentationRegistry.getArguments().getString("catalogSample") != "true") return
        runBlocking {
            val genres = GenreRepository().getGenres()
            val movies = MovieRepository()
            val shows = SeriesRepository()
            for (show in listOf(false, true)) {
                suspend fun page(genre: Int, filter: FilterType) = if (show)
                    shows.getSeries(0, genre, filter).map { it.toMovie() }
                else movies.getMovies(0, genre, filter)
                val first = page(0, FilterType.DEFAULT)
                val genre = first.flatMap { it.genres }.first { tag -> genres.any { it.id == tag.id && tag.id > 0 } }
                val matching = page(genre.id, FilterType.DEFAULT)
                val years = page(0, FilterType.BY_YEAR).map { it.year }.filter { it > 0 }
                val scores = page(0, FilterType.BY_IMDB).map { it.imdb }.filter { it > 0 }
                android.util.Log.i("FilmexData", "series=$show matched=" + matching.size + " yearDesc=" +
                    (years.isNotEmpty() && years == years.sortedDescending()) + " scoreDesc=" +
                    (scores.isNotEmpty() && scores == scores.sortedDescending()))
                if (show) {
                    val episodes = SeasonsRepository().getSeasons(first.first().id).flatMap { it.episodes }
                    android.util.Log.i("FilmexData","episodes=" + episodes.size + " ids=" +
                        episodes.count { it.id > 0 } + " media=" + episodes.sumOf { it.sources.size })
                }
            }
        }
    }
}
