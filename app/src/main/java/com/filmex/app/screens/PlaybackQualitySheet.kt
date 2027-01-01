package com.filmex.app.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.filmex.app.R
import com.filmex.app.components.Cinema
import com.filmex.app.components.FilmexBottomSheet
import com.filmex.app.data.model.Movie
import com.filmex.app.data.model.Source
import com.filmex.app.utils.LanguageUtils.digits

private val resolution = Regex("""(?<![0-9])(2160|1440|1080|720|576|540|480|360|240)[pP]?(?![0-9])""")

@Composable
internal fun PlaybackQualitySheet(movie: Movie, dismiss: () -> Unit, play: (Source) -> Unit) {
    FilmexBottomSheet(stringResource(R.string.ui_choose_quality_to_play), dismiss) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = LocalConfiguration.current.screenHeightDp.dp * .62f),
            verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(movie.image.ifBlank { movie.cover }, null, Modifier.size(48.dp, 68.dp)
                        .clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(movie.title, style = MaterialTheme.typography.titleMedium, maxLines = 2,
                            overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.quality_count, digits(movie.sources.size.toString())),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(movie.sources) { source ->
                val quality = source.qualityLabel
                val match = resolution.find(quality)
                val label = if (match == null) quality else quality.removeRange(match.range).trim(' ', '-', '•', '|')
                Surface(onClick = { play(source) }, modifier = Modifier.fillMaxWidth(), shape = Cinema.corner,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(Modifier.heightIn(min = 70.dp).padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (match != null) {
                            Text(match.groupValues[1] + "p", Modifier.background(MaterialTheme.colorScheme.primary.copy(.12f),
                                RoundedCornerShape(9.dp)).padding(horizontal = 10.dp, vertical = 7.dp),
                                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
                        }
                        Text(label.ifBlank { stringResource(R.string.ui_play_in_filmex) }, Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium)
                        Box(Modifier.size(38.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.PlayArrow, stringResource(R.string.play_quality, quality),
                                tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }
    }
}
