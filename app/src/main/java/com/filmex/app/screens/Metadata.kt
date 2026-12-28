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
fun Metadata(entry: Movie) {
    val facts = remember(entry) {
        buildList<Pair<ImageVector, String>> {
            if (entry.imdb in .1..10.0) add(Icons.Default.Star to digits(entry.imdb.toString()))
            if (entry.year > 0) add(Icons.Default.DateRange to digits(entry.year.toString()))
            entry.duration?.takeUnless { it.isBlank() || it == "null" }?.let { add(Icons.Default.Schedule to digits(it)) }
            entry.country.filter { it.title.isNotBlank() }.forEach { add(Icons.Default.Flag to it.title) }
            entry.genres.filter { it.title.isNotBlank() }.forEach { add(Icons.Default.Movie to it.title) }
            entry.sources.map { it.quality }.distinct().filter { it.isNotBlank() }.forEach { add(Icons.Default.Hd to it) }
        }
    }
    if (facts.isEmpty()) return
    LazyRow(contentPadding = PaddingValues(horizontal = Cinema.gutter, vertical = Cinema.gap),
        horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        items(facts) { (icon, value) ->
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(5.dp))
                    Column {
                        val label = when (icon) {
                            Icons.Default.Star -> com.filmex.app.R.string.score_label
                            Icons.Default.DateRange -> com.filmex.app.R.string.years_label
                            Icons.Default.Schedule -> com.filmex.app.R.string.runtime_label
                            Icons.Default.Flag -> com.filmex.app.R.string.country
                            Icons.Default.Movie -> com.filmex.app.R.string.genres_list
                            else -> com.filmex.app.R.string.quality_label
                        }
                        Text(androidx.compose.ui.res.stringResource(label), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(value, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}
