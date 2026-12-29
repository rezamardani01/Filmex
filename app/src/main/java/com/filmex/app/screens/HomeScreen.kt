package com.filmex.app.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*

import com.filmex.app.data.model.FilterType
import com.filmex.app.utils.LanguageUtils.digits
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.focus.onFocusChanged
import androidx.navigation.NavController
import com.filmex.app.data.model.Movie
import com.filmex.app.ui.movies.MoviesViewModel
import com.filmex.app.ui.series.SeriesViewModel
import com.filmex.app.utils.DeviceUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(films: MoviesViewModel, shows: SeriesViewModel, nav: NavController, search: com.filmex.app.ui.search.SearchViewModel, book: ShelfBook) {
    val context = LocalContext.current
    val movies = films.movies
    val originals = shows.series
    val series = remember(originals) { originals.map { it.toMovie() } }
    fun open(m: Movie, show: Boolean = false) {
        if (show) {
            val entry = originals.firstOrNull { it.id == m.id } ?: return
            StorageUtils.saveSeriesToFile(context, entry)
        } else {
            StorageUtils.saveMovieToFile(context, m)
        }
        nav.navigate(if (show) "single_series/${m.id}" else "single_movie/${m.id}")
    }
    val year = remember { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }
    val latest = Shelf(stringResource(R.string.new_movies), order = FilterType.BY_YEAR)
    val page = book[latest]
    LaunchedEffect(book.generation, latest) { book.load(latest) }
    val previous = book.lastSpotlight
    val featured = remember(page.entries, films.recent, year, book.randomSeed, previous) {
        if (previous == null) return@remember emptyList<Movie>()
        spotlight(page.entries, year, book.randomSeed, previous).ifEmpty { spotlight(films.recent, year, book.randomSeed, previous) }
    }
    LaunchedEffect(featured) {
        if (featured.isNotEmpty()) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            context.getSharedPreferences("catalog", 0).edit()
                .putStringSet("spotlight", featured.map { it.id.toString() }.toSet()).apply()
        }
    }
    val favorites by produceState(emptyList<com.filmex.app.data.model.FavoriteItem>(), context) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            StorageUtils.loadAllFavorites(context)
        }
    }
    val (genreTiles, countries) = book.catalog
    val labels = LocalContext.current.resources
    val shelves = remember(book.catalog, year, labels) {
        val genres = genreTiles.sortedBy {
            when (genreScene(it.title)) { 1 -> 0; 0 -> 1; 12 -> 2; 6 -> 3; else -> 4 }
        }
        val regional = countries.map {
            Shelf(regions[it.title.trim().lowercase()] ?: it.title, region = it.id)
        }
        val moviesByGenre = genres.map { Shelf(it.title, genre = it.id) }
        buildList {
            add(Shelf(labels.getString(R.string.new_movies)))
            add(Shelf(labels.getString(R.string.new_shows), true))
            addAll(moviesByGenre.take(3))
            regional.firstOrNull { it.title == "ترکیه" }?.let { add(it) }
            add(Shelf(labels.getString(R.string.top_movies), order = FilterType.BY_IMDB))
            add(Shelf(labels.getString(R.string.top_series), true, order = FilterType.BY_IMDB))
            add(Shelf(labels.getString(R.string.year_shelf, labels.getString(R.string.movies), digits(year.toString())),
                order = FilterType.BY_YEAR, year = year))
            add(Shelf(labels.getString(R.string.year_shelf, labels.getString(R.string.series), digits(year.toString())),
                true, order = FilterType.BY_YEAR, year = year))
            addAll(moviesByGenre.drop(3))
            genres.forEach { add(Shelf(labels.getString(R.string.series) + " • " + it.title, true, it.id)) }
            addAll(regional.filterNot { it.title == "ترکیه" })
        }
    }
    // Populate the two initial rows before scrolling, using the existing first pages.
    LaunchedEffect(book.generation, films.recent, films.isLoading) {
        if (!films.isLoading && films.recent.isNotEmpty()) book.load(shelves[0], seed = films.recent)
    }
    LaunchedEffect(book.generation, series, shows.isLoading) {
        if (!shows.isLoading && shows.selectedGenreId == 0 && shows.selectedFilterType == FilterType.DEFAULT &&
            shows.currentPage == 0 && series.isNotEmpty()) book.load(shelves[1], seed = series)
    }
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = films.isLoading && movies.isNotEmpty(),
        onRefresh = { book.refresh(); films.refresh(); shows.refresh(); films.loadGenres(); search.loadCountries() }
    ) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item("spotlight", contentType = "hero") {
            Box(Modifier.fillMaxWidth()) {
            if (featured.isNotEmpty()) {
            val pager = rememberPagerState { featured.size }
            HorizontalPager(pager) { i ->
                val m = featured[i]
                Box(Modifier.fillMaxWidth().heightIn(min = 325.dp, max = 460.dp).aspectRatio(1.13f)) {
                    AsyncImage(m.cover.ifBlank { m.image }, null, Modifier.matchParentSize(),
                        error = painterResource(R.drawable.cover_stub), contentScale = ContentScale.Crop)
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black))))
                    Column(Modifier.align(Alignment.BottomStart).padding(horizontal = Cinema.gutter, vertical = 24.dp)) {
                        FilmexRatingBadge(m.imdb)
                        Text(m.title, color = Color.White, style = MaterialTheme.typography.headlineSmall,
                            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
                        Text((m.genres.take(2).map { it.title } + listOfNotNull(m.year.takeIf { it > 0 }?.let { com.filmex.app.utils.LanguageUtils.digits(it.toString()) }))
                            .joinToString(" • "), color = Color.White, maxLines = 1)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilmexButton(stringResource(R.string.details)) { open(m) }
                            if (m.sources.isNotEmpty()) IconButton(onClick = {
                                com.filmex.app.VideoPlayerActivity.play(context,
                                    com.filmex.app.WatchPoint(m.id, m.title, m.image), m.sources.first(), m.sources)
                            }) {
                                Icon(Icons.Default.PlayArrow, stringResource(R.string.ui_play), tint = Color.White)
                            }
                        }
                    }
                }
            }
            Row(Modifier.align(Alignment.BottomCenter).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(featured.size) { i ->
                    Box(Modifier.width(if (pager.currentPage == i) 22.dp else 9.dp).height(3.dp)
                        .background(if (pager.currentPage == i) MaterialTheme.colorScheme.primary else Color.Gray, Cinema.corner))
                }
            }
            } else Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                if (previous == null || films.isLoading || page.busy || (page.next == 0 && !page.failed)) FilmexLoading()
                else if (films.errorMessage != null || page.failed) FilmexErrorState { book.refresh(); films.retry() }
                else FilmexEmptyState()
            }
            Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Black.copy(.84f), Color.Transparent)))
                .padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.filmex_symbol), null, Modifier.size(32.dp))
                Text(stringResource(R.string.app_name), Modifier.weight(1f).padding(horizontal = 6.dp),
                    color = Color.White, style = MaterialTheme.typography.titleLarge)
                IconButton({ nav.navigate("search") { launchSingleTop = true } }) {
                    Icon(Icons.Default.Search, stringResource(R.string.search), tint = Color.White)
                }
                IconButton({ nav.navigate("downloads") { launchSingleTop = true } }) {
                    Icon(Icons.Default.Download, stringResource(R.string.dl_title), tint = Color.White)
                }
            }
            }
        }
        item("resume") { com.filmex.app.ResumeRow() }
        item("genres", contentType = "genres") {
            FilmexSectionHeader(stringResource(R.string.genres_list))
            if (genreTiles.isEmpty()) GenreStatus(films, shows)
            LazyRow(contentPadding = PaddingValues(horizontal = Cinema.gutter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { GenreTile(stringResource(R.string.ui_all_genres), films.selectedGenreId == 0) {
                    nav.navigate("genres")
                } }
                items(genreTiles, key = { it.id }) { genre ->
                    GenreTile(genre.title, films.selectedGenreId == genre.id) { films.selectGenre(genre.id); nav.navigate("movies") }
                }
            }
        }
        item("countries", contentType = "countries") {
            FilmexSectionHeader(stringResource(R.string.country_list))
            if (countries.isEmpty()) {
                if (search.isCountriesLoading) FilmexLoading() else FilmexErrorState { search.loadCountries() }
            }
            LazyRow(contentPadding = PaddingValues(horizontal = Cinema.gutter), horizontalArrangement = Arrangement.spacedBy(Cinema.gap)) {
                items(countries, key = { it.id }) { country ->
                    FlagCard(country) { nav.navigate("country/${country.id}") }
                }
            }
        }

        if (favorites.isNotEmpty()) item {
            FilmexSectionHeader(stringResource(R.string.favorites))
            LazyRow(contentPadding = PaddingValues(horizontal = Cinema.gutter), horizontalArrangement = Arrangement.spacedBy(Cinema.gap)) {
                items(favorites, key = { "${it.type}:${it.id}" }) { f ->
                    OutlinedButton(onClick = {
                        StorageUtils.saveFavoriteToDatabase(context, f)
                        nav.navigate("single_${f.type}/${f.id}")
                    }) { Text(f.title) }
                }
            }
        }
        if (shows.errorMessage != null && series.isEmpty()) item { FilmexErrorState { shows.retry() } }
        itemsIndexed(shelves, contentType = { _, _ -> "titles" }, key = { index, shelf -> "shelf-${shelf.shows}-${shelf.order}-${shelf.year}-${shelf.genre}-${shelf.region}" }) { index, shelf ->
            val seed = when {
                index == 0 && films.selectedGenreId == 0 && films.selectedFilterType == FilterType.DEFAULT && films.currentPage == 0 ->
                    if (films.isLoading) emptyList() else movies.takeIf { it.isNotEmpty() }
                index == 1 && shows.selectedGenreId == 0 && shows.selectedFilterType == FilterType.DEFAULT && shows.currentPage == 0 ->
                    if (shows.isLoading) emptyList() else series.takeIf { it.isNotEmpty() }
                else -> null
            }
            ShelfRow(shelf, book, nav, seed)
        }
    }
    }
}

@Composable
fun FilmexLoadingIndicator() {
    FilmexLoading()
}

@Composable
fun FilmexSkeleton() {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "loading")
    val pulse by transition.animateFloat(
        initialValue = .45f, targetValue = .9f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(750), androidx.compose.animation.core.RepeatMode.Reverse
        ), label = "pulse"
    )
    Box(Modifier.fillMaxWidth().aspectRatio(.54f).clip(Cinema.corner)
        .graphicsLayer { alpha = pulse }.background(MaterialTheme.colorScheme.surfaceVariant))
}

@Composable
private fun GenreStatus(films: MoviesViewModel, shows: SeriesViewModel) {
    if (films.genresLoading || shows.genresLoading || films.isLoading || shows.isLoading) FilmexLoading()
    else FilmexErrorState { films.loadGenres(); shows.loadGenres() }
}

@Composable
fun GenreBrowser(films: MoviesViewModel, shows: SeriesViewModel, nav: NavController, book: ShelfBook) {
    var series by rememberSaveable { mutableStateOf(false) }
    val rows = book.catalog.genres
    Column(Modifier.fillMaxSize().padding(horizontal = Cinema.gutter)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.genres_list), Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            IconButton({ nav.navigate("search") { launchSingleTop = true } }) {
                Icon(Icons.Default.Search, stringResource(R.string.search))
            }
        }
        FilmTabs(listOf(stringResource(R.string.movies), stringResource(R.string.series)), if (series) 1 else 0) { series = it == 1 }
        if (rows.isEmpty()) GenreStatus(films, shows)
        fun pick(id: Int) {
            if (series) shows.selectGenre(id) else films.selectGenre(id)
            nav.navigate(if (series) "series" else "movies") { launchSingleTop = true }
        }
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(144.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            items(rows.size, key = { rows[it].id }) { i ->
                val genre = rows[i]
                GenreTile(genre.title, false) {
                    pick(genre.id)
                }
            }
        }
    }
}
