package com.filmex.app.screens

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.filmex.app.data.model.*
import com.filmex.app.ui.movies.MoviesViewModel
import com.filmex.app.ui.series.SeriesViewModel
import com.filmex.app.ui.search.SearchViewModel
import kotlinx.coroutines.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class Catalog(val genres: List<Genre> = emptyList(), val countries: List<Country> = emptyList())

@Composable
internal fun SyncCatalog(book: ShelfBook, films: MoviesViewModel, shows: SeriesViewModel, search: SearchViewModel) {
    val context = LocalContext.current.applicationContext
    LaunchedEffect(book, films, shows, search) {
        val prefs = withContext(Dispatchers.IO) {
            regions.size // Prepare localized country names outside the first frame.
            context.getSharedPreferences("catalog", 0)
        }
        if (book.lastSpotlight == null) {
            book.lastSpotlight = withContext(Dispatchers.IO) {
                prefs.getStringSet("spotlight", emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
            }
        }
        var previous = withContext(Dispatchers.IO) {
            runCatching { Json.decodeFromString<Catalog>(prefs.getString("index", null).orEmpty()) }
                .getOrDefault(Catalog())
        }
        previous = previous.copy(genres = mainGenres(previous.genres))
        book.catalog = previous
        snapshotFlow {
            // Capture references on the UI thread, not every tag in a multi-page archive.
            Triple(films.genres to shows.genres, search.countries, films.movies to shows.series)
        }.collect { (indexes, source, pages) ->
            val next = withContext(Dispatchers.Default) {
                val (movies, series) = pages
                val countries = (source + movies.flatMap { it.country } + series.flatMap { it.country } + previous.countries)
                    .filter { it.id > 0 && it.title.isNotBlank() && it.title != "Unknown" }
                    .distinctBy { it.id }.sortedBy { regions[it.title.trim().lowercase()] ?: it.title }
                val genres = mainGenres(indexes.first + indexes.second).ifEmpty {
                    mainGenres(previous.genres + movies.flatMap { it.genres } + series.flatMap { it.genres })
                }
                Catalog(genres, countries)
            }
            if (next != previous) {
                book.catalog = next
                previous = next
                withContext(Dispatchers.IO) {
                    prefs.edit().putString("index", Json.encodeToString(next)).apply()
                }
            }
        }
    }
}

internal fun spotlight(entries: List<Movie>, year: Int, seed: Int, previous: Set<Int> = emptySet()): List<Movie> {
    val dated = entries.filter { it.type == "movie" && it.year in 1888..year && it.title.isNotBlank() }
        .distinctBy { it.id }.sortedByDescending { it.year }
    val newest = dated.firstOrNull()?.year ?: return emptyList()
    return dated.takeWhile { it.year >= newest - 1 }.take(24).shuffled(kotlin.random.Random(seed))
        .sortedBy { it.id in previous }.take(6)
}
