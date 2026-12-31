@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.filmex.app.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.filmex.app.components.GenreFilterSection
import com.filmex.app.data.model.Genre
import com.filmex.app.data.model.Movie
import com.filmex.app.ui.movies.MoviesViewModel
import com.filmex.app.utils.DeviceUtils
import com.filmex.app.utils.StorageUtils

@Composable
fun MoviesScreen(
    viewModel: MoviesViewModel = viewModel(),
    navController: NavController? = null,
    knownGenres: List<com.filmex.app.data.model.Genre> = emptyList(),
    countries: List<com.filmex.app.data.model.Country> = emptyList()
) {
    val sourceRows = viewModel.movies
    val query = viewModel.query
    val input = remember(sourceRows) { sourceRows }
    val matches = com.filmex.app.components.archiveResults(input, query.filters)
    val movies = matches
    val isLoading = viewModel.isLoading
    val isLoadingMore = viewModel.isLoadingMore
    val errorMessage = viewModel.errorMessage
    val genres = knownGenres.ifEmpty { mainGenres(viewModel.genres) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Genre filter section
        GenreFilterSection(
            title = com.filmex.app.R.string.movies, search = { navController?.navigate("search") { launchSingleTop = true } },
            input = input, filteredCount = matches.size, genres = genres, countries = countries,
            query = query, update = viewModel::select
        )

        when {
            isLoading && movies.isEmpty() -> {
                // Show modern loading animation when initial movies are loading
                LoadingScreen()
            }
            errorMessage != null && movies.isEmpty() -> {
                ErrorScreen(
                    errorMessage = errorMessage,
                    onRetry = { viewModel.retry() }
                )
            }
            movies.isEmpty() -> {
                com.filmex.app.components.ArchiveEmpty(
                    viewModel.canLoadMore, isLoadingMore, viewModel::nextPage
                )
            }
            else -> {
                androidx.compose.runtime.key(query) {
                    MovieGrid(
                        movies = movies,
                        isLoading = isLoading,
                        isLoadingMore = isLoadingMore,
                        errorMessage = errorMessage,
                        onRetry = { viewModel.retry() },
                        onRefresh = { viewModel.refresh() },
                        onLoadMore = viewModel::nextPage,
                        manual = query.manualPaging, more = viewModel.canLoadMore,
                        navController = navController
                    )
                }
            }
        }
    }
}

@Composable
fun LoadingScreen() = PosterLoadingGrid(com.filmex.app.R.string.ui_loading_movies)

@Composable
fun MovieGrid(
    movies: List<Movie>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    manual: Boolean = false, more: Boolean = true,
    navController: NavController? = null
) {
    val moviesList = movies
    val context = LocalContext.current

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isLoading, onRefresh = onRefresh
    ) {
    LazyVerticalGrid(
        columns = when {
            DeviceUtils.isTv(LocalContext.current) -> GridCells.Adaptive(170.dp)
            androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp <= 340 -> GridCells.Fixed(2)
            else -> GridCells.Adaptive(136.dp)
        },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp,16.dp,16.dp,16.dp + com.filmex.app.navigation.LocalFooter.current),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(moviesList, key = { _, item -> item.id }, contentType = { _, _ -> "poster" }) { index, movie ->
            MovieItem(
                movie = movie,
                onClick = {
                    // Save movie to storage
                    StorageUtils.saveMovieToFile(context, movie)
                    // Navigate to single movie screen
                    navController?.navigate("single_movie/${movie.id}")
                }
            )

            // Load more when we're near the end of the list
            if (!manual && more && index >= moviesList.size - 3) {
                LaunchedEffect(Unit) {
                    onLoadMore()
                }
            }
        }

        if (manual && more && !isLoadingMore && errorMessage == null) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                androidx.compose.material3.OutlinedButton(onClick = onLoadMore) {
                    androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.next_page))
                }
            }
        }
        if (isLoadingMore) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Modern animated loading indicator
                    ModernCircularProgressIndicator()
                }
            }
        }

        if (errorMessage != null) {
            item {
                ErrorItem(
                    errorMessage = errorMessage,
                    onRetry = onRetry
                )
            }
        }

        // Add a small spacer at the bottom to avoid excessive padding
        item {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
    }
}

@Composable
fun ModernCircularProgressIndicator() {
    FilmexLoadingIndicator()
}

@Composable
fun MovieItem(
    movie: Movie,
    onClick: () -> Unit
) {
    FilmexContentCard(movie, onClick = onClick)
}

@Composable
fun ErrorScreen(
    errorMessage: String,
    onRetry: () -> Unit
) {
    com.filmex.app.components.FilmexErrorState(onRetry)
}

@Composable
fun ErrorItem(
    errorMessage: String,
    onRetry: () -> Unit
) {
    com.filmex.app.components.FilmexErrorState(onRetry)
}
