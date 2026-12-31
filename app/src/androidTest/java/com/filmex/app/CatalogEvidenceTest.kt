package com.filmex.app

import androidx.test.platform.app.InstrumentationRegistry
import com.filmex.app.data.model.*
import com.filmex.app.data.repository.*
import kotlinx.coroutines.runBlocking
import org.junit.Test

class CatalogEvidenceTest {
    @Test fun sampleThroughAppRepositories() {
        org.junit.Assume.assumeTrue("Only sample on the dedicated catalogue emulator",
            InstrumentationRegistry.getArguments().getString("catalogSample") == "true")
        runBlocking {
            val genres = GenreRepository().getGenres()
            val movies = MovieRepository()
            val shows = SeriesRepository()
            val action = genres.firstOrNull { it.title.trim() == "اکشن" }
            if (action != null) {
                val rows = movies.getMovies(0, action.id, FilterType.BY_IMDB)
                check(rows.isNotEmpty())
                check(rows.all { it.type == "movie" && it.genres.any { tag -> tag.id == action.id } })
                android.util.Log.i("FilmexData", "actionByScore=${rows.size} " +
                    "firstIds=${rows.take(5).map { it.id }} sources=${rows.take(5).map { it.sources.size }}")
            }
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
