package com.filmex.app.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.filmex.app.R
import com.filmex.app.data.model.*
import com.filmex.app.screens.FilterPanel

@Composable
fun GenreFilterSection(
    title: Int, search: () -> Unit,
    genres: List<Genre>, selectedGenreId: Int, selectedFilterType: FilterType,
    onGenreSelected: (Int) -> Unit, onFilterTypeSelected: (FilterType) -> Unit,
    input: List<Movie>, filteredCount: Int, refinement: Refinement, update: (Refinement) -> Unit
) {
    var panel by rememberSaveable { mutableIntStateOf(0) }
    val orders = listOf(R.string.ui_default, R.string.ui_by_year, R.string.ui_by_imdb)
    val all = stringResource(R.string.ui_all_genres)
    val category = genres.firstOrNull { it.id == selectedGenreId }?.title ?: all
    Column(Modifier.fillMaxWidth().padding(horizontal = Cinema.gutter)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            IconButton(search) { Icon(Icons.Default.Search, stringResource(R.string.search)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(category, stringResource(orders[selectedFilterType.ordinal])).forEachIndexed { index, text ->
                Surface(onClick = { panel = index + 1 }, modifier = Modifier.weight(1f),
                    shape = Cinema.corner, color = MaterialTheme.colorScheme.onSurface.copy(.075f)) {
                    Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (index == 0) Icons.Default.Category else Icons.Default.Sort, null,
                            Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(text, Modifier.weight(1f).padding(horizontal = 6.dp), maxLines = 1,
                            overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                        Icon(Icons.Default.ExpandMore, null, Modifier.size(16.dp))
                    }
                }
            }
        }
        FilterPanel(input, filteredCount, refinement, update)
    }
    if (panel != 0) FilmexBottomSheet(stringResource(if (panel == 1) R.string.ui_genres else R.string.fx_sort), { panel = 0 }) {
        var query by remember { mutableStateOf("") }
        if (panel == 1) OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text(stringResource(R.string.search)) }, shape = Cinema.corner)
        val options = if (panel == 1) listOf(0 to all) + genres.distinctBy { it.id }
            .filter { it.id > 0 && it.title.contains(query.trim(), true) }.map { it.id to it.title }
            else orders.mapIndexed { i, label -> i to stringResource(label) }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
            items(options, key = { it.first }) { (id, label) ->
                val selected = if (panel == 1) selectedGenreId == id else selectedFilterType.ordinal == id
                TextButton(onClick = {
                    if (panel == 1) onGenreSelected(id) else onFilterTypeSelected(FilterType.values()[id])
                    update(Refinement())
                    panel = 0
                }, modifier = Modifier.fillMaxWidth()) {
                    Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                    if (selected) Icon(Icons.Default.Check, null)
                }
            }
        }
    }
}
