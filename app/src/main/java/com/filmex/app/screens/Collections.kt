package com.filmex.app.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.filmex.app.R
import com.filmex.app.components.*
import com.filmex.app.utils.StorageUtils

import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.filmex.app.data.model.*
import com.filmex.app.utils.LanguageUtils.digits
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.lifecycle.ViewModel
import androidx.navigation.NavController
import com.filmex.app.data.repository.MovieRepository
import com.filmex.app.data.repository.SeriesRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

data class Shelf(val title: String, val shows: Boolean = false, val genre: Int = 0,
    val order: FilterType = FilterType.DEFAULT, val year: Int = 0, val region: Int = 0) : java.io.Serializable

data class Page(val entries: List<Movie> = emptyList(), val next: Int = 0,
    val busy: Boolean = false, val failed: Boolean = false, val end: Boolean = false)

class ShelfBook : ViewModel() {
    var catalog by mutableStateOf(Catalog())
        internal set
    var lastSpotlight by mutableStateOf<Set<Int>?>(null)
        internal set
    val randomSeed = kotlin.random.Random.nextInt()
    // Keep only IDs for evicted shelves so scrolling back cannot reassign their posters.
    private val candidates = mutableStateMapOf<Shelf, List<Pair<String, Int>>>()
    fun previews(order: List<Shelf>, featured: List<Movie>) =
        uniquePreviews(order, candidates, featured.map { it.type to it.id })

    private val slots = Semaphore(2)
    private val regions = com.filmex.app.data.repository.CountryPostersRepository()
    private val movies = MovieRepository()
    private val series = SeriesRepository()
    private val pages = LinkedHashMap<Shelf, MutableState<Page>>(32, .75f, true)

    private fun trimPages() {
        val it = pages.entries.iterator()
        while (pages.size > 32 && it.hasNext()) {
            val (key, page) = it.next()
            // Keep the spotlight and initial pages. An active load must retain its state holder.
            if (!page.value.busy && (key.region != 0 || key.genre != 0 || key.year != 0)) it.remove()
        }
    }
    private fun state(key: Shelf) = pages.getOrPut(key) { mutableStateOf(Page()) }
    var generation by mutableIntStateOf(0)
        private set

    operator fun get(key: Shelf): Page {
        generation
        return state(key).value
    }

    fun refresh() {
        // Keep the last rendered rows until fresh page zero replaces them.
        pages.values.forEach { it.value = Page(entries = it.value.entries.take(12)) }
        generation++
    }

    suspend fun load(key: Shelf, more: Boolean = false, seed: List<Movie>? = null) {
        val old = get(key)
        if (old.busy || old.end || (!more && old.next > 0)) return
        val token = generation
        state(key).value = old.copy(busy = true, failed = false)
        try {
            val result = seed ?: slots.withPermit {
                if (key.region > 0) regions.getPostersByCountry(key.region, old.next, key.order)
                    .filter { poster -> (poster.isMovie() || poster.isSeries()) && poster.country.any { it.id == key.region } }
                    .map { it.toMovie() }
                else if (key.shows) series.getSeries(old.next, key.genre, key.order).map { it.toMovie() }
                else movies.getMovies(old.next, key.genre, key.order)
            }
            currentCoroutineContext().ensureActive()
            if (token != generation) return
            val previous = if (old.next == 0) emptyList() else old.entries
            val entries = (previous + result.filter {
                it.title.isNotBlank() && (key.year == 0 || it.year == key.year) &&
                    (key.order != FilterType.BY_IMDB || it.imdb in 0.1..10.0)
            }).distinctBy { it.type to it.id }
            candidates[key] = entries.take(60).map { it.type to it.id }
            state(key).value = Page(entries, old.next + 1, end = result.isEmpty() || entries.size == previous.size)
            trimPages()
        } catch (error: Exception) {
            if (token == generation) state(key).value = old.copy(failed = currentCoroutineContext().isActive)
            currentCoroutineContext().ensureActive()
        }
    }
}

private fun openEntry(context: android.content.Context, nav: NavController, entry: Movie, show: Boolean) {
    if (show || entry.type == "serie") {
        with(entry) {
            StorageUtils.saveSeriesToFile(context, Series(id, type, title, description, year, imdb,
                rating, duration, image, cover, genres, country, trailer, facts))
        }
    } else StorageUtils.saveMovieToFile(context, entry)
    nav.navigate(if (show || entry.type == "serie") "single_series/${entry.id}" else "single_movie/${entry.id}")
}

@Composable
fun ShelfRow(key: Shelf, book: ShelfBook, nav: NavController, seed: List<Movie>?,
             previews: State<Map<Shelf, Set<Pair<String, Int>>>>) {
    val page = book[key]
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allowed = previews.value[key].orEmpty()
    val shown = remember(page.entries, allowed) {
        page.entries.filter { (it.type to it.id) in allowed }
    }
    LaunchedEffect(key, book.generation, page.next, shown.size) {
        // At most one extra page when overlaps leave too few cards.
        if (page.next == 1 && !page.end && !page.busy && !page.failed && shown.size < 4)
            book.load(key, more = true)
    }
    LaunchedEffect(key, book.generation, seed?.isEmpty()) {
        if (seed?.isEmpty() == true) return@LaunchedEffect
        book.load(key, seed = seed)
    }
    when {
        page.failed && shown.isEmpty() -> Row(Modifier.fillMaxWidth().padding(horizontal = Cinema.gutter),
            verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.retry_shelf, key.title), Modifier.weight(1f))
            TextButton(onClick = { scope.launch { book.load(key, more = page.next > 0) } }) { Text(stringResource(R.string.ui_retry)) }
        }
        shown.isEmpty() && (page.busy || (page.next == 0 && !page.end)) -> Row(Modifier.fillMaxWidth().padding(Cinema.gutter), horizontalArrangement = Arrangement.spacedBy(Cinema.gap)) {
            repeat(3) {
                Box(Modifier.width(if (com.filmex.app.utils.DeviceUtils.isTv(context)) Cinema.tvPoster else Cinema.poster)
                    .padding(top = 36.dp, bottom = 36.dp).aspectRatio(2f / 3)
                    .background(MaterialTheme.colorScheme.surfaceVariant, Cinema.corner))
            }
        }
        shown.isNotEmpty() -> {
            Row(Modifier.fillMaxWidth().padding(horizontal = Cinema.gutter), verticalAlignment = Alignment.CenterVertically) {
                Text(key.title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (page.failed) TextButton(onClick = { scope.launch { book.load(key, more = page.next > 0) } }) {
                    Text(stringResource(R.string.ui_retry))
                }
                TextButton(onClick = {
                    nav.currentBackStackEntry?.savedStateHandle?.set("shelf", key)
                    nav.navigate("collection")
                }) {
                    Text(stringResource(R.string.see_all))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(16.dp))
                }
            }
            LazyRow(contentPadding = PaddingValues(horizontal = Cinema.gutter),
                horizontalArrangement = Arrangement.spacedBy(Cinema.gap)) {
                items(shown, contentType = { "poster" }, key = { "${it.type}:${it.id}" }) { entry ->
                    Box(Modifier.width(if (com.filmex.app.utils.DeviceUtils.isTv(context)) Cinema.tvPoster else Cinema.poster)) {
                        FilmexContentCard(entry, compact = true) { openEntry(context, nav, entry, key.shows) }
                    }
                }
            }
        }
    }
}

@Composable
fun CollectionScreen(key: Shelf, book: ShelfBook, nav: NavController) {
    val page = book[key]
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var filter by rememberSaveable { mutableStateOf(Refinement()) }
    val matches = remember(page.entries, filter) { filter.filter(page.entries) }
    LaunchedEffect(key) { book.load(key) }
    Column(Modifier.fillMaxSize().padding(horizontal = Cinema.gutter)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilmexIconButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.ui_back)) { nav.popBackStack() }
            FilmexSectionHeader(key.title)
        }
        FilterPanel(page.entries, matches.size, filter) { filter = it }
        LazyVerticalGrid(GridCells.Adaptive(136.dp), Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Cinema.gap), horizontalArrangement = Arrangement.spacedBy(Cinema.gap)) {
            items(matches, key = { "${it.type}:${it.id}" }) { movie ->
                FilmexContentCard(movie) { openEntry(context, nav, movie, key.shows) }
            }
        }
        when {
            page.busy -> FilmexLoading()
            page.failed -> FilmexErrorState { scope.launch { book.load(key, more = true) } }
            !page.end -> TextButton(onClick = { scope.launch { book.load(key, more = true) } },
                modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.next_page)) }
            matches.isEmpty() -> FilmexEmptyState()
        }
    }
}
