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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
fun Metadata(entry: Movie, seasons: Int = 0) {
    val yes = stringResource(R.string.fx_yes)
    val no = stringResource(R.string.fx_no)
    val facts = remember(entry, seasons, yes, no) {
        buildList<Triple<ImageVector, Int, String>> {
            fun fact(icon: ImageVector, label: Int, value: String?) {
                value?.trim()?.takeUnless { it.isBlank() || it.lowercase() in listOf("null","unknown","n/a") }
                    ?.let { add(Triple(icon, label, digits(it))) }
            }
            if (entry.imdb in .1..10.0) fact(Icons.Default.Star, R.string.score_label, entry.imdb.toString())
            if (entry.year > 0) fact(Icons.Default.DateRange, R.string.years_label, entry.year.toString())
            entry.runtimeMinutes()?.let { fact(Icons.Default.Schedule, R.string.runtime_label, "$it دقیقه") }
            fact(Icons.Default.Flag, R.string.country, entry.country.joinToString("، ") { regions[it.title.trim().lowercase()] ?: it.title })
            fact(Icons.Default.Movie, R.string.genres_list, genreTitles(entry.genres, 6).joinToString("، "))
            fact(Icons.Default.Hd, R.string.quality_label, entry.sources.map { it.qualityLabel }
                .filter { it.isNotBlank() && it != "Unknown" }.distinct().joinToString(" • "))
            with(entry.facts) {
                fact(Icons.Default.Language, R.string.fx_language, language)
                fact(Icons.Default.Mic, R.string.fx_dub, dubbed?.let { if (it) yes else no })
                fact(Icons.Default.Subtitles, R.string.fx_sub, subtitles?.let { if (it) yes else no })
                fact(Icons.Default.Badge, R.string.fx_age, age)
                if (entry.type != "movie") fact(Icons.Default.Tv, R.string.fx_release, release)
            }
            if (seasons > 0) fact(Icons.Default.Layers, R.string.fx_seasons, seasons.toString())
        }.chunked(2)
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        facts.forEach { pair ->
            Row(Modifier.fillMaxWidth().height((68 * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(1f)).dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (icon, label, value) ->
                    Surface(Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = .045f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = .11f))) {
                        Row(Modifier.heightIn(min = 66.dp).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, null, Modifier.size(22.dp), tint = if (label == R.string.score_label)
                                Color(0xFFFFCB44) else MaterialTheme.colorScheme.primary)
                            Column(Modifier.padding(start = 9.dp)) {
                                Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(if (value.length > 23) value.take(22).trimEnd() + "…" else value, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun Synopsis(description: String, title: String) {
    val text = remember(description, title) { com.filmex.app.utils.synopsisText(description, title) }
    if (text.isEmpty()) return
    Surface(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.onSurface.copy(.045f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(.11f))) {
        Column(Modifier.padding(14.dp)) {
            Text(stringResource(R.string.ui_description), style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary)
            ExpandableText(text = text, modifier = Modifier.fillMaxWidth())
        }
    }
}
