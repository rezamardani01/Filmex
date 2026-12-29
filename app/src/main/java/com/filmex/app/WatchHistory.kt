package com.filmex.app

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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import kotlinx.coroutines.*
import android.content.Context
import com.filmex.app.data.repository.SearchRepository
import com.filmex.app.data.repository.SeasonsRepository
import com.filmex.app.screens.cinemaTap
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class WatchPoint(
    val id: Int, val title: String, val image: String,
    val season: Int = -1, val episode: Int = -1,
    val seasonNumber: Int = 0, val episodeNumber: Int = 0,
    val source: Int = -1, val position: Long = 0, val duration: Long = 0, val updated: Long = 0
) {
    val key get() = "$id:$season:$episode"
    val fraction get() = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val completed get() = duration > 0 && fraction >= .95f
    val resumable get() = position >= 1000 && duration > position && !completed
}

object History {
    private fun prefs(context: Context) = context.getSharedPreferences("continue_playback", 0)

    fun list(context: Context): List<WatchPoint> = prefs(context).all.values.mapNotNull {
        runCatching { Json.decodeFromString<WatchPoint>(it as String) }.getOrNull()
    }.filter { it.resumable }.sortedByDescending { it.updated }.map { point ->
        if (point.title.any { it in 'آ'..'ی' }) point else {
            val name = if (point.episode >= 0) StorageUtils.loadSeriesFromFile(context, point.id)?.title
                else StorageUtils.loadMovieFromFile(context, point.id)?.title
            if (name.isNullOrBlank()) point else point.copy(title = name)
        }
    }

    fun read(context: Context, point: WatchPoint): Long {
        val record = prefs(context).getString(point.key, null) ?: return 0
        return runCatching { Json.decodeFromString<WatchPoint>(record).position }.getOrDefault(0)
    }

    fun save(context: Context, point: WatchPoint) {
        if (point.id < 0) return
        if (point.completed) remove(context, point)
        else if (point.resumable) prefs(context).edit().putString(point.key, Json.encodeToString(point)).apply()
    }

    fun remove(context: Context, point: WatchPoint) = prefs(context).edit().remove(point.key).apply()
    fun clear(context: Context) = prefs(context).edit().clear().apply()

    suspend fun resume(context: Context, point: WatchPoint) {
        val sources = withContext(Dispatchers.IO) {
            if (point.episode >= 0) {
                SeasonsRepository().getSeasons(point.id).find { it.id == point.season }
                    ?.episodes?.find { it.id == point.episode }?.sources
            } else {
                StorageUtils.loadMovieFromFile(context, point.id)?.sources
                    ?: SearchRepository().search(point.title).posters
                        .find { it.isMovie() && it.id == point.id }?.sources
            }
        }.orEmpty()
        val prefs = context.getSharedPreferences("experience", 0)
        val preferred = if (prefs.getBoolean("reuse_quality", true)) prefs.getString("quality", null) else null
        val picked = sources.find { it.id == point.source } ?: sources.find { it.quality == preferred }
            ?: sources.firstOrNull() ?: error("missing")
        VideoPlayerActivity.play(context, point, picked, sources)
    }
}

@Composable
fun ResumeRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf(emptyList<WatchPoint>()) }
    var busy by remember { mutableStateOf<String?>(null) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) scope.launch {
                entries = withContext(Dispatchers.IO) { History.list(context) }
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    if (entries.isEmpty()) return
    FilmexSectionHeader(stringResource(R.string.resume_title))
    LazyRow(contentPadding = PaddingValues(horizontal = Cinema.gutter),
        horizontalArrangement = Arrangement.spacedBy(Cinema.gap)) {
        items(entries, key = { it.key }) { point ->
            Column(Modifier.width(172.dp).cinemaTap {
                if (busy == null) scope.launch {
                    busy = point.key
                    try { History.resume(context, point) }
                    catch (e: Exception) {
                        currentCoroutineContext().ensureActive()
                        android.widget.Toast.makeText(context, R.string.resume_unavailable, android.widget.Toast.LENGTH_SHORT).show()
                    } finally { busy = null }
                }
            }.clip(Cinema.corner).background(MaterialTheme.colorScheme.surface)) {
                Box {
                    AsyncImage(point.image, null, Modifier.fillMaxWidth().height(116.dp),
                        contentScale = ContentScale.Crop, error = painterResource(R.drawable.poster_stub))
                    IconButton(onClick = {
                        History.remove(context, point)
                        entries = entries - point
                    }, modifier = Modifier.align(Alignment.TopEnd)) {
                        Icon(Icons.Default.Close, stringResource(R.string.resume_remove),
                            Modifier.background(Color.Black.copy(.76f), Cinema.corner), tint = Color.White)
                    }
                    if (busy == point.key) Box(Modifier.align(Alignment.Center)) { FilmexLoading() }
                }
                LinearProgressIndicator(progress = { point.fraction }, modifier = Modifier.fillMaxWidth())
                Column(Modifier.padding(9.dp)) {
                    Text(point.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                    if (point.episode >= 0) Text(stringResource(R.string.resume_episode,
                        digits(point.seasonNumber.toString()), digits(point.episodeNumber.toString())),
                        style = MaterialTheme.typography.labelSmall)
                    Text(stringResource(R.string.resume_label, digits((100 * point.fraction).toInt().toString())),
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
