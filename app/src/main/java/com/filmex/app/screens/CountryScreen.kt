package com.filmex.app.screens
import androidx.compose.foundation.layout.*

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.filmex.app.data.model.FilterType
import com.filmex.app.data.model.Poster
import com.filmex.app.ui.country.CountryViewModel
import com.filmex.app.utils.DeviceUtils
import com.filmex.app.utils.StorageUtils

@Composable
fun CountryScreen(
    countryId: Int,
    viewModel: CountryViewModel = viewModel(),
    navController: NavController? = null
) {
    // Set the country ID when the screen is first loaded
    LaunchedEffect(countryId) {
        viewModel.setCountryId(countryId)
    }

    val posters = viewModel.posters
    val countryName = viewModel.countryName
    val isLoading = viewModel.isLoading
    val isLoadingMore = viewModel.isLoadingMore
    val errorMessage = viewModel.errorMessage
    val selectedFilterType = viewModel.selectedFilterType

    Column(
        modifier = Modifier.fillMaxSize()
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController?.popBackStack() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_back)
                )
            }

            Text(
                text = regions[countryName.trim().lowercase()] ?: countryName,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp)
            )

            // Filter icon button
            var filterMenuExpanded by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { filterMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_filter),
                        modifier = Modifier.size(24.dp)
                    )
                }

                DropdownMenu(
                    expanded = filterMenuExpanded,
                    onDismissRequest = { filterMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_default)) },
                        onClick = {
                            viewModel.selectFilterType(FilterType.DEFAULT)
                            filterMenuExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_by_year)) },
                        onClick = {
                            viewModel.selectFilterType(FilterType.BY_YEAR)
                            filterMenuExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_by_imdb)) },
                        onClick = {
                            viewModel.selectFilterType(FilterType.BY_IMDB)
                            filterMenuExpanded = false
                        }
                    )
                }
            }
        }

        // Show selected filter type
        if (selectedFilterType != FilterType.DEFAULT) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = when (selectedFilterType) {
                        FilterType.DEFAULT -> ""
                        FilterType.BY_YEAR -> androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_by_year)
                        FilterType.BY_IMDB -> androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_by_imdb)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Content
        when {
            isLoading && posters.isEmpty() -> {
                // Show modern loading animation when initial posters are loading
                CountryLoadingScreen()
            }
            errorMessage != null && posters.isEmpty() -> {
                CountryErrorScreen(
                    errorMessage = errorMessage,
                    onRetry = { viewModel.retry() }
                )
            }
            posters.isEmpty() -> com.filmex.app.components.FilmexEmptyState(
                androidx.compose.ui.res.stringResource(com.filmex.app.R.string.no_match))
            else -> {
                CountryPosterGrid(
                    posters = posters,
                    isLoading = isLoading,
                    isLoadingMore = isLoadingMore,
                    errorMessage = errorMessage,
                    onRetry = { viewModel.retry() },
                    onRefresh = { viewModel.refresh() },
                    onLoadMore = { viewModel.loadMorePosters() },
                    navController = navController
                )
            }
        }
    }
}

@Composable
fun CountryLoadingScreen() {
    val shimmerColor = MaterialTheme.colorScheme.surfaceVariant
    val shimmerColorShade = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        com.filmex.app.components.FilmexLoading(message = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_loading_content))

        AnimatedVisibility(
            visible = true,
            enter = fadeIn(initialAlpha = 0.3f),
            exit = fadeOut()
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(if (DeviceUtils.isTv(LocalContext.current)) 170.dp else 136.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(6) { // Show 6 loading placeholders
                    CountryShimmerPosterItem(shimmerColor, shimmerColorShade)
                }
            }
        }
    }
}

@Composable
fun CountryShimmerPosterItem(
    shimmerColor: Color,
    shimmerColorShade: Color
) {
    FilmexSkeleton()
}

@Composable
fun CountryPosterGrid(
    posters: List<Poster>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    navController: NavController? = null
) {
    val postersList = posters
    val context = LocalContext.current

    LazyVerticalGrid(
        columns = GridCells.Adaptive(if (DeviceUtils.isTv(LocalContext.current)) 170.dp else 136.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(postersList, key = { _, item -> "${item.type}:${item.id}" }, contentType = { _, _ -> "poster" }) { index, poster ->
            CountryPosterItem(
                poster = poster,
                onClick = {
                    if (poster.isMovie()) {
                        // Save movie to storage and navigate to single movie screen
                        StorageUtils.saveMovieToFile(context, poster.toMovie())
                        navController?.navigate("single_movie/${poster.id}")
                    } else if (poster.isSeries()) {
                        // Save series to storage and navigate to single series screen
                        StorageUtils.saveSeriesToFile(context, poster.toSeries())
                        navController?.navigate("single_series/${poster.id}")
                    }
                }
            )

            // Load more when we're near the end of the list
            if (index >= postersList.size - 3) {
                LaunchedEffect(Unit) {
                    onLoadMore()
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
                    CountryModernCircularProgressIndicator()
                }
            }
        }

        if (errorMessage != null) {
            item {
                CountryErrorItem(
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

@Composable
fun CountryModernCircularProgressIndicator() {
    FilmexLoadingIndicator()
}

@Composable
fun CountryPosterItem(
    poster: Poster,
    onClick: () -> Unit
) {
    FilmexContentCard(poster.toMovie(), onClick = onClick)
}

@Composable
fun CountryErrorScreen(
    errorMessage: String,
    onRetry: () -> Unit
) {
    com.filmex.app.components.FilmexErrorState(onRetry)
}

@Composable
fun CountryErrorItem(
    errorMessage: String,
    onRetry: () -> Unit
) {
    com.filmex.app.components.FilmexErrorState(onRetry)
}
