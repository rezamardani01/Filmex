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

private val orders = listOf(R.string.server_order, R.string.newest, R.string.oldest,
    R.string.highest, R.string.lowest, R.string.ascending, R.string.descending)

@Composable
private fun Options(title: Int, options: List<String>, selected: Set<String>, choose: (String) -> Unit) {
    if (options.isEmpty()) return
    Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(options) { value ->
            FilmexFilterChip(value, value in selected) { choose(value) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterPanel(input: List<Movie>, resultSize: Int, active: Refinement, update: (Refinement) -> Unit) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val sorts = orders.map { stringResource(it) }
    val kinds = input.map { it.type }.distinct().associateWith {
        stringResource(if (it == "movie") R.string.kind_movie else R.string.kind_series)
    }
    val tags = listOfNotNull(kinds[active.kind], active.country.ifBlank { null },
        active.quality.ifBlank { null }, if (active.firstYear > 0) digits("${active.firstYear}–${active.lastYear}") else null,
        if (active.minScore > 0 || active.maxScore < 10) digits("IMDb ${active.minScore}–${active.maxScore}") else null,
        if (active.order != Order.ORIGINAL) sorts[active.order.ordinal] else null) + active.genres
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.result_count, digits(resultSize.toString())), Modifier.weight(1f))
        TextButton(onClick = { visible = true }) {
            Text(stringResource(R.string.filter_count, digits(tags.size.toString())))
        }
    }
    if (tags.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        item { TextButton(onClick = { update(Refinement()) }) { Text(stringResource(R.string.reset_filters)) } }
        items(tags) { FilmexFilterChip(it, true) { visible = true } }
    }
    if (!visible) return
    var draft by remember(active) { mutableStateOf(active) }
    ModalBottomSheet(onDismissRequest = { visible = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Cinema.gutter).navigationBarsPadding()) {
            Text(stringResource(R.string.local_only), style = MaterialTheme.typography.bodySmall)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Options(R.string.sort_by, sorts, setOf(sorts[draft.order.ordinal])) {
                    draft = draft.copy(order = Order.values()[sorts.indexOf(it)])
                }
                if (kinds.size > 1) Options(R.string.type_label, kinds.values.distinct(), setOfNotNull(kinds[draft.kind])) {
                    val type = kinds.entries.first { e -> e.value == it }.key
                    draft = draft.copy(kind = if (type == draft.kind) "" else type)
                }
                Options(R.string.genres_list, mainGenres(input.flatMap { it.genres }).map { it.title }, draft.genres) {
                    draft = draft.copy(genres = if (it in draft.genres) draft.genres - it else draft.genres + it)
                }
                Options(R.string.country_list, input.flatMap { it.country }.map { it.title }.distinct(), setOf(draft.country)) {
                    draft = draft.copy(country = if (it == draft.country) "" else it)
                }
                Options(R.string.quality_label, input.flatMap { it.sources }.map { it.qualityLabel }.filter { it.isNotBlank() }.distinct(), setOf(draft.quality)) {
                    draft = draft.copy(quality = if (it == draft.quality) "" else it)
                }
                val years = input.map { it.year }.filter { it > 0 }
                if (years.distinct().size > 1) {
                    val low = years.min()
                    val high = years.max()
                    val a = draft.firstYear.takeIf { it > 0 } ?: low
                    val b = draft.lastYear.takeIf { it > 0 } ?: high
                    Text(stringResource(R.string.years_label) + digits("  $a – $b"))
                    RangeSlider(value = a.toFloat()..b.toFloat(), valueRange = low.toFloat()..high.toFloat(),
                        onValueChange = { draft = draft.copy(firstYear = it.start.toInt(), lastYear = it.endInclusive.toInt()) })
                }
                if (input.any { it.imdb > 0 }) {
                    Text(stringResource(R.string.score_label) + digits("  ${draft.minScore} – ${draft.maxScore}"))
                    RangeSlider(value = draft.minScore..draft.maxScore, valueRange = 0f..10f, steps = 19,
                        onValueChange = { draft = draft.copy(minScore = it.start, maxScore = it.endInclusive) })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                FilmexButton(stringResource(R.string.apply_filters)) { update(draft); visible = false }
                TextButton(onClick = { update(Refinement()); visible = false }) { Text(stringResource(R.string.reset_filters)) }
            }
        }
    }
}
