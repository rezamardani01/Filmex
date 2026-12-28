package com.filmex.app.screens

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

@Composable
fun FilmexMovieCard(movie: Movie, onClick: () -> Unit) {
    var focus by remember { mutableStateOf(false) }
    val border by animateColorAsState(if (focus) Color.White else Color.Transparent, label = "focus")
    Card(Modifier.fillMaxWidth().border(3.dp, border, Cinema.corner)
        .onFocusChanged { focus = it.isFocused }.clickable(onClick = onClick), shape = Cinema.corner) {
        Box {
            AsyncImage(movie.image, null, Modifier.fillMaxWidth().aspectRatio(2f / 3),
                error = painterResource(R.drawable.poster_stub), contentScale = ContentScale.Crop)
            Box(Modifier.padding(6.dp)) { FilmexRatingBadge(movie.imdb) }
        }
        Column(Modifier.padding(Cinema.gap)) {
            Text(movie.title, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall)
            Text(listOfNotNull(movie.year.takeIf { it > 0 }?.let { com.filmex.app.utils.LanguageUtils.digits(it.toString()) },
                movie.sources.firstOrNull()?.quality?.takeIf { it.isNotBlank() }).joinToString("  •  "),
                maxLines = 1, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun HomeScreen(films: MoviesViewModel, shows: SeriesViewModel, nav: NavController, countries: List<com.filmex.app.data.model.Country>) {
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
    val featured = remember(movies) { movies.take(6) }
    val favorites by produceState(emptyList<com.filmex.app.data.model.FavoriteItem>(), context) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            StorageUtils.loadAllFavorites(context)
        }
    }
    val posterWidth = if (DeviceUtils.isTv(context)) 178.dp else 142.dp
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            FilmexTopBar { nav.navigate("search") }
        }
        if (featured.isNotEmpty()) item {
            val pager = rememberPagerState { featured.size }
            HorizontalPager(pager) { i ->
                val m = featured[i]
                Box(Modifier.fillMaxWidth().heightIn(min = 260.dp, max = 420.dp).aspectRatio(1.55f)) {
                    AsyncImage(m.cover.ifBlank { m.image }, null, Modifier.matchParentSize(),
                        error = painterResource(R.drawable.cover_stub), contentScale = ContentScale.Crop)
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black))))
                    Column(Modifier.align(Alignment.BottomStart).padding(Cinema.gutter)) {
                        FilmexRatingBadge(m.imdb)
                        Text(m.title, color = Color.White, style = MaterialTheme.typography.headlineSmall,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text((m.genres.take(2).map { it.title } + listOfNotNull(m.year.takeIf { it > 0 }?.let { com.filmex.app.utils.LanguageUtils.digits(it.toString()) }))
                            .joinToString(" • "), color = Color.White, maxLines = 1)
                        FilmexButton(stringResource(R.string.details)) { open(m) }
                    }
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.page_of, com.filmex.app.utils.LanguageUtils.digits((i + 1).toString()), com.filmex.app.utils.LanguageUtils.digits(featured.size.toString())), Modifier.align(Alignment.TopEnd).padding(16.dp), color = Color.White)
                }
            }
        } else item {
            if (films.isLoading) Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) { FilmexLoading() }
            else if (films.errorMessage != null) FilmexErrorState { films.retry() }
            else FilmexEmptyState()
        }
        item {
            FilmexSectionHeader(stringResource(R.string.genres_list))
            LazyRow(contentPadding = PaddingValues(horizontal = Cinema.gutter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { GenreTile(stringResource(R.string.ui_all_genres), films.selectedGenreId == 0) {
                    films.selectGenre(0)
                    nav.navigate("movies")
                } }
                items(films.genres) { genre ->
                    GenreTile(genre.title, films.selectedGenreId == genre.id) { films.selectGenre(genre.id); nav.navigate("movies") }
                }
            }
        }
        if (countries.isNotEmpty()) item {
            FilmexSectionHeader(stringResource(R.string.country_list))
            LazyRow(contentPadding = PaddingValues(horizontal = Cinema.gutter), horizontalArrangement = Arrangement.spacedBy(Cinema.gap)) {
                items(countries) { country ->
                    FlagCard(country) { nav.navigate("country/${country.id}") }
                }
            }
        }
        if (favorites.isNotEmpty()) item {
            FilmexSectionHeader(stringResource(R.string.favorites))
            LazyRow(contentPadding = PaddingValues(horizontal = Cinema.gutter), horizontalArrangement = Arrangement.spacedBy(Cinema.gap)) {
                items(favorites) { f ->
                    OutlinedButton(onClick = {
                        StorageUtils.saveFavoriteToDatabase(context, f)
                        nav.navigate("single_${f.type}/${f.id}")
                    }) { Text(f.title) }
                }
            }
        }
        if (shows.errorMessage != null && series.isEmpty()) item { FilmexErrorState { shows.retry() } }
        items(listOf(R.string.movies, R.string.series, R.string.top_rated)) { title ->
            val list = when (title) {
                R.string.movies -> movies
                R.string.series -> series
                else -> remember(movies) { movies.filter { it.imdb in 0.1..10.0 }.sortedByDescending { it.imdb }.take(12) }
            }
            if (list.isNotEmpty()) {
                val label = when {
                    title == R.string.movies && films.selectedFilterType == com.filmex.app.data.model.FilterType.DEFAULT -> R.string.new_movies
                    title == R.string.series && shows.selectedFilterType == com.filmex.app.data.model.FilterType.DEFAULT -> R.string.new_shows
                    else -> title
                }
                FilmexSectionHeader(stringResource(label))
                LazyRow(contentPadding = PaddingValues(horizontal = Cinema.gutter), horizontalArrangement = Arrangement.spacedBy(Cinema.gap)) {
                    items(list.take(20)) { m ->
                        Box(Modifier.width(posterWidth)) {
                            FilmexMovieCard(m) {
                                open(m, title == R.string.series)
                            }
                        }
                    }
                }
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
    val alpha by transition.animateFloat(
        initialValue = .45f, targetValue = .9f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(750), androidx.compose.animation.core.RepeatMode.Reverse
        ), label = "pulse"
    )
    Box(Modifier.fillMaxWidth().aspectRatio(.54f).clip(Cinema.corner)
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha)))
}
