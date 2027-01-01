package com.filmex.app.screens
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.filmex.app.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.focus.onFocusChanged
import com.filmex.app.data.model.Poster
import com.filmex.app.ui.search.SearchViewModel
import com.filmex.app.utils.DeviceUtils
import com.filmex.app.utils.StorageUtils

private enum class SearchPhase { Idle, Typing, Loading, Results, Empty, Error }

@Composable
fun SearchScreen(
    viewModel: SearchViewModel = viewModel(),
    navController: NavController? = null
) {
    val context = LocalContext.current
    val history = remember { context.getSharedPreferences("search_history", 0) }
    var recent by remember { mutableStateOf(history.getString("titles", "").orEmpty().lines().filter { it.isNotBlank() }) }
    LaunchedEffect(viewModel.completedQuery) {
        viewModel.completedQuery?.let { query ->
            recent = com.filmex.app.utils.LanguageUtils.recentQueries(recent, query)
            history.edit().putString("titles", recent.joinToString("\n")).apply()
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        val blank = viewModel.searchQuery.isBlank()
        AnimatedVisibility(visible = blank, enter = fadeIn(tween(140)) + androidx.compose.animation.expandVertically(tween(180)),
            exit = fadeOut(tween(100)) + androidx.compose.animation.shrinkVertically(tween(150))) {
            com.filmex.app.components.FilmexSectionHeader(stringResource(R.string.ui_search_for_movies_and_series))
        }
        FilmexSearchBar(viewModel)
        AnimatedVisibility(visible = blank && recent.isNotEmpty()) {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.recent_queries), Modifier.weight(1f))
                    androidx.compose.material3.TextButton(onClick = {
                        history.edit().clear().apply()
                        recent = emptyList()
                    }) { Text(stringResource(R.string.clear_queries)) }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recent.distinct(), key = { it }) { title ->
                        androidx.compose.material3.OutlinedButton(onClick = {
                            viewModel.updateSearchQuery(title)
                            viewModel.triggerSearch()
                        }) {
                            Text(title, Modifier.widthIn(max = 200.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        val phase = when {
            blank -> SearchPhase.Idle
            viewModel.isLoading -> SearchPhase.Loading
            viewModel.errorMessage != null -> SearchPhase.Error
            viewModel.searchResults.isNotEmpty() -> SearchPhase.Results
            viewModel.hasSearched -> SearchPhase.Empty
            else -> SearchPhase.Typing
        }
        AnimatedContent(
            targetState = phase,
            modifier = Modifier.fillMaxWidth().weight(1f),
            transitionSpec = {
                (fadeIn(tween(160)) + slideInVertically(tween(180)) { it / 40 }) togetherWith fadeOut(tween(90))
            },
            label = "Search state"
        ) { state ->
            Column(Modifier.fillMaxSize()) {
                when (state) {
                    SearchPhase.Loading -> LoadingScreen()
                    SearchPhase.Error -> com.filmex.app.components.FilmexErrorState { viewModel.triggerSearch() }
                    SearchPhase.Results -> {
                        val query = viewModel.completedQuery
                        var active by androidx.compose.runtime.saveable.rememberSaveable(query) {
                            mutableStateOf(com.filmex.app.data.model.Refinement())
                        }
                        val results = viewModel.searchResults
                        val index = remember(results) { results.associateBy { it.type to it.id } }
                        val input = remember(results) { index.values.map { it.toMovie() } }
                        val matches = remember(input, active) { active.filter(input).mapNotNull { index[it.type to it.id] } }
                        FilterPanel(input, matches.size, active) { active = it }
                        androidx.compose.runtime.key(active, query) {
                            if (matches.isEmpty()) com.filmex.app.components.FilmexEmptyState(stringResource(R.string.no_match))
                            else SearchResultsGrid(matches, navController, context)
                        }
                    }
                    SearchPhase.Idle, SearchPhase.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(if (state == SearchPhase.Empty) R.string.no_match else R.string.ui_enter_a_keyword_to_start_searching),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SearchPhase.Typing -> Unit
                }
            }
        }
    }
}

@Composable
fun SearchResultsGrid(
    posters: List<Poster>,
    navController: NavController?,
    context: Context
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(if (DeviceUtils.isTv(LocalContext.current)) 170.dp else 136.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(0.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(posters, key = { "${it.type}:${it.id}" }) { poster ->
            PosterItem(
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
        }
    }
}

@Composable
fun PosterItem(
    poster: Poster,
    onClick: () -> Unit
) {
    FilmexContentCard(poster.toMovie(), onClick = onClick)
}
@Composable
fun FilmexSearchBar(viewModel: SearchViewModel) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val accent by animateColorAsState(
        if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160), label = "Search focus"
    )

    // Request focus when the screen is first displayed to ensure keyboard opens on TV
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

        // Search bar
        TextField(
            value = viewModel.searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .focusRequester(focusRequester)
                .clickable {
                    // Ensure keyboard opens when clicking on the TextField on TV
                    focusRequester.requestFocus()
                },
            placeholder = {
                Text(
                    text = stringResource(R.string.query_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingIcon = {
                IconButton(onClick = {
                    // Trigger search when clicking search icon
                    if (viewModel.searchQuery.isNotEmpty()) {
                        viewModel.triggerSearch()
                        focusManager.clearFocus()
                    }
                }) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_search),
                        tint = accent
                    )
                }
            },
            trailingIcon = {
                androidx.compose.animation.AnimatedVisibility(
                    visible = viewModel.searchQuery.isNotEmpty(),
                    enter = fadeIn(tween(120)) + scaleIn(tween(150), initialScale = 0.85f),
                    exit = fadeOut(tween(90)) + scaleOut(tween(100), targetScale = 0.85f)
                ) {
                    IconButton(onClick = {
                        viewModel.clearSearch()
                        focusRequester.requestFocus()
                    }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(
                onSearch = {
                    // Trigger search when pressing Enter
                    if (viewModel.searchQuery.isNotEmpty()) {
                        viewModel.triggerSearch()
                    }
                    focusManager.clearFocus()
                }
            ),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            shape = RoundedCornerShape(14.dp),
            singleLine = true
        )
}
