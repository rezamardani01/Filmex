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
                for (row in rows.take(5)) {
                    // Public record metadata only. Never log descriptions, paths or query strings.
                    val kinds = row.sources.map { it.type }.filter { it.matches(Regex("[a-zA-Z0-9]{1,14}")) }.distinct()
                    val suffix = row.sources.map { android.net.Uri.parse(it.url).lastPathSegment.orEmpty()
                        .substringAfterLast('.', "none").lowercase() }
                        .filter { it in listOf("mp4","mkv","m3u8","mpd","exe","apk","zip","rar","none","webm") }.distinct()
                    val label = row.title.take(32).filter { it in 'آ'..'ی' && it.isLetter() || it == ' ' }
                    android.util.Log.i("FilmexData", "id=${row.id} type=${row.type} title=$label score=${row.imdb} " +
                        "tags=${row.genres.map { it.id }} runtime=${row.runtimeMinutes()} kinds=$kinds media=$suffix " +
                        "count=${row.sources.size} plot=${row.description.length} original=${!row.facts.originalTitle.isNullOrEmpty()}")
                }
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
                    val labels = episodes.take(5).map { e -> e.title.take(48).filter { it.isLetterOrDigit() || it == ' ' } }
                    android.util.Log.i("FilmexData","Episode labels="+labels)
                    android.util.Log.i("FilmexData","episodes=" + episodes.size + " ids=" +
                        episodes.count { it.id > 0 } + " media=" + episodes.sumOf { it.sources.size })
                }
            }
        }
    }
}
