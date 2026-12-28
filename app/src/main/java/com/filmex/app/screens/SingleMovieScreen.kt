package com.filmex.app.screens

import androidx.compose.ui.graphics.graphicsLayer

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.filmex.app.VideoPlayerActivity
import com.filmex.app.components.DownloadOptionsDialog
import com.filmex.app.components.ExpandableText
import com.filmex.app.data.model.FavoriteItem
import com.filmex.app.data.model.Movie
import com.filmex.app.data.model.Source
import com.filmex.app.utils.DownloadUtils
import com.filmex.app.utils.StorageUtils

class MovieDetailState : androidx.lifecycle.ViewModel() {
    var entry by mutableStateOf<Movie?>(null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleMovieScreen(
    movieId: Int,
    navController: NavController,
    candidates: List<Movie>
) {
    val state = androidx.lifecycle.viewmodel.compose.viewModel<MovieDetailState>()
    val movie = state.entry
    val context = LocalContext.current
    
    var resolving by remember { mutableStateOf(true) }
    LaunchedEffect(movieId) {
        if (state.entry == null) state.entry = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { StorageUtils.loadMovieFromFile(context, movieId) }
        resolving = false
    }
    
    // Directly render content without Scaffold since it's already in MainScreen's Scaffold
    if (movie != null) {
        MovieDetailsContent(
            movie = movie,
            related = remember(movie, candidates) {
                val genres = movie.genres.map { it.id }.filter { it > 0 }.toSet()
                candidates.filter { candidate ->
                    candidate.id != movie.id && candidate.genres.any { it.id in genres }
                }.sortedByDescending { candidate -> candidate.genres.count { it.id in genres } }.take(8)
            },
            onRelated = { entry ->
                StorageUtils.saveMovieToFile(context, entry)
                navController.navigate("single_movie/${entry.id}")
            },
            onBackClick = { navController.popBackStack() },
            onPlayClick = { source ->
                // Launch video player activity
                movie?.let { entry ->
                    VideoPlayerActivity.play(context, com.filmex.app.WatchPoint(entry.id, entry.title, entry.image),
                        source, entry.sources)
                }
            },
            // Remove any padding from parent Scaffold to use full screen
            modifier = Modifier.fillMaxSize()
        )
    } else if (resolving) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { FilmexLoadingIndicator() }
    } else {
        // Show loading or error state
        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_back)
                    )
                }
                Text(
                    text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_movie_not_found),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        }
    }
}

@Composable
fun MovieDetailsContent(
    related: List<Movie>,
    onRelated: (Movie) -> Unit,
    movie: Movie,
    onBackClick: () -> Unit,
    onPlayClick: (Source) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    var showQualities by remember { mutableStateOf(false) }
    var selectedSource by remember { mutableStateOf<Source?>(null) }
    var showSourceDialog by remember { mutableStateOf(false) }
    
    // Source selection dialog
    if (showSourceDialog && selectedSource != null) {
        SourceOptionsDialog(
            label = movie.title,
            source = selectedSource!!,
            onDismiss = { showSourceDialog = false },
            onDownload = { source ->
                showSourceDialog = false
                DownloadUtils.openUrl(context, source.url)
            },
            onPlay = { source ->
                showSourceDialog = false
                onPlayClick(source)
            }
        )
    }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Movie header with background cover and foreground image
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 332.dp, max = 480.dp).aspectRatio(1.45f)
        ) {
            // Background cover image (blurred)
            Image(
                painter = rememberAsyncImagePainter(
                    ImageRequest.Builder(LocalContext.current)
                        .data(movie.cover.ifBlank { movie.image })
                        .error(com.filmex.app.R.drawable.cover_stub)
                        .crossfade(true)
                        .build()
                ),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
                contentScale = ContentScale.Crop
            )
            
            // Gradient overlay for better text visibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.08f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
            )
            
            // Row to contain poster and movie details side by side
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Foreground movie poster
                var showImageDialog by remember { mutableStateOf(false) }
                
                Image(
                    painter = rememberAsyncImagePainter(
                        ImageRequest.Builder(LocalContext.current)
                            .data(movie.image)
                            .error(com.filmex.app.R.drawable.poster_stub)
                            .crossfade(true)
                            .build()
                    ),
                    contentDescription = movie.title,
                    modifier = Modifier
                        .height(200.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showImageDialog = true },
                    contentScale = ContentScale.Fit
                )
                
                // Image URL dialog
                if (showImageDialog) {
                    AlertDialog(
                        onDismissRequest = { showImageDialog = false },
                        title = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_image_options)) },
                        text = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_choose_an_action_for_this_image)) },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    DownloadUtils.copyToClipboard(context, movie.image)
                                    showImageDialog = false
                                }
                            ) {
                                Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_copy_image_url))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { showImageDialog = false }
                            ) {
                                Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_cancel))
                            }
                        }
                    )
                }
                
                // Movie details to the right of the poster
                Column(
                    modifier = Modifier
                        .padding(start = 16.dp)
                        .weight(1f)
                ) {
                    // Movie title
                    Text(
                        text = movie.title,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    // Country and year
                    val countryText = if (movie.country.isNotEmpty()) {
                        "${movie.country.joinToString("، ") { it.title }} (${movie.year})"
                    } else {
                        "(${movie.year})"
                    }
                    
                    Text(
                        text = countryText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // Rating
                    com.filmex.app.components.FilmexRatingBadge(movie.imdb)
                }
            }
            
            // Back button
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .padding(16.dp)
                    .align(Alignment.TopStart)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_back),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            
            // Favorite button
            var isFavorite by remember { mutableStateOf(false) }
            val heartScale = androidx.compose.animation.core.animateFloatAsState(
                if (isFavorite) 1.16f else 1f, label = "saved")
            val context = LocalContext.current
            val movieId = movie.id
            
            // Check if movie is already favorite
            LaunchedEffect(movieId) {
                isFavorite = StorageUtils.isFavorite(context, movieId, "movie")
            }
            
            var showRemoveFavoriteDialog by remember { mutableStateOf(false) }
            
            // Confirmation dialog for removing from favorites
            if (showRemoveFavoriteDialog) {
                AlertDialog(
                    onDismissRequest = { showRemoveFavoriteDialog = false },
                    title = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_remove_from_favorites)) },
                    text = { Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_are_you_sure_you_want_to_remove_this_movie_from_your_favorites)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                StorageUtils.removeFavorite(context, movieId, "movie")
                                isFavorite = false
                                showRemoveFavoriteDialog = false
                                // Show toast
                                android.widget.Toast.makeText(context, context.getString(com.filmex.app.R.string.message_removed_from_favorites), android.widget.Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_remove))
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showRemoveFavoriteDialog = false }
                        ) {
                            Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_cancel))
                        }
                    }
                )
            }
            
            IconButton(
                onClick = {
                    if (isFavorite) {
                        // Show confirmation dialog instead of directly removing
                        showRemoveFavoriteDialog = true
                    } else {
                        // Convert movie to favorite item with sources
                        val favoriteItem = FavoriteItem(
                            id = movie.id,
                            type = "movie",
                            title = movie.title,
                            description = movie.description,
                            year = movie.year,
                            imdb = movie.imdb,
                            rating = movie.rating,
                            duration = movie.duration,
                            image = movie.image,
                            cover = movie.cover,
                            genres = movie.genres,
                            country = movie.country,
                            sources = movie.sources // Include sources in favorites
                        )
                        StorageUtils.saveFavorite(context, favoriteItem)
                        isFavorite = true
                        // Show toast
                        android.widget.Toast.makeText(context, context.getString(com.filmex.app.R.string.message_added_to_favorites), android.widget.Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .padding(16.dp)
                    .align(Alignment.TopEnd)
            ) {
                Icon(
                    modifier = Modifier.graphicsLayer {
                            scaleX = heartScale.value
                            scaleY = heartScale.value
                        },
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_favorite),
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        
        movie.sources.firstOrNull()?.let { first ->
            Button(
                onClick = {
                    if (movie.sources.size == 1) onPlayClick(first)
                    else showQualities = true
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Icon(Icons.Default.PlayArrow, null)
                Text(androidx.compose.ui.res.stringResource(
                    if (movie.sources.size == 1) com.filmex.app.R.string.play_now
                    else com.filmex.app.R.string.play_options
                ))
            }
        }
        if (showQualities) {
            com.filmex.app.components.FilmexBottomSheet(
                androidx.compose.ui.res.stringResource(com.filmex.app.R.string.play_options),
                dismiss = { showQualities = false }
            ) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    movie.sources.forEach { source ->
                        TextButton(onClick = { showQualities = false; onPlayClick(source) }) {
                            Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.quality_source, source.quality, source.type))
                        }
                    }
                }
            }
        }
        Metadata(movie)

        // Description
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_description),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        
        // Set layout direction to RTL for the description text
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ExpandableText(
                text = movie.description,
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp)
                    .fillMaxWidth()
            )
        }
        
        // Sources/Quality options
        if (movie.sources.isNotEmpty()) {
            Text(
                text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_available_qualities),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)
            )
            
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp)
            ) {
                movie.sources.forEach { source ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedSource = source
                                showSourceDialog = true
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = source.quality,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_play),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
        
        if (related.isNotEmpty()) {
            com.filmex.app.components.FilmexSectionHeader(
                androidx.compose.ui.res.stringResource(com.filmex.app.R.string.related_titles))
            LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                items(related, key = { it.id }) { candidate ->
                    Box(Modifier.width(com.filmex.app.components.Cinema.poster)) {
                        FilmexContentCard(candidate, compact = true) { onRelated(candidate) }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun SourceOptionsDialog(
    label: String,
    source: Source,
    onDismiss: () -> Unit,
    onDownload: (Source) -> Unit,
    onPlay: (Source) -> Unit
) {
    val context = LocalContext.current
    var showDownloadOptions by remember { mutableStateOf(false) }
    
    if (showDownloadOptions) {
        DownloadOptionsDialog(
            title = label,
            source = source,
            onDismiss = { showDownloadOptions = false },
            onCopyLink = { DownloadUtils.copyToClipboard(context, source.url) },
            onDownloadWithBrowser = { DownloadUtils.openUrl(context, source.url) },
            onDownloadWithADM = { DownloadUtils.openWithADM(context, source.url) },
            onOpenInVLC = { DownloadUtils.openWithVLC(context, source.url) },
            onOpenInMXPlayer = { DownloadUtils.openWithMXPlayer(context, source.url) },
            onOpenInKMPlayer = { DownloadUtils.openWithKMPlayer(context, source.url) }
        )
    }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = source.quality,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_choose_an_action_for_this_video_quality),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { showDownloadOptions = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = androidx.compose.material3.ButtonDefaults.elevatedButtonElevation()
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_download),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_download_options))
                }
                
                Button(
                    onClick = { onPlay(source) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    elevation = androidx.compose.material3.ButtonDefaults.elevatedButtonElevation()
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_play),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_play_in_filmex))
                }
                
                // Cancel button moved to the bottom of the dialog
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_cancel))
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 6.dp
    )
}


fun openUrl(context: Context, url: String) {
    DownloadUtils.openUrl(context, url)
}

